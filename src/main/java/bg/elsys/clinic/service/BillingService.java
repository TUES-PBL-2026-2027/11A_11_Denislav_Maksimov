package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.InvoiceLine;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.pricing.PricingService;
import bg.elsys.clinic.pricing.Quote;
import bg.elsys.clinic.repository.DocumentNumbers;
import bg.elsys.clinic.repository.InvoiceRepository;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Invoices for closed visits. An invoice is never edited: a mistake is cancelled with a storno invoice
 * that repeats every line with the opposite sign, and then a new invoice is issued if needed.
 */
@Service
public class BillingService {

    public record DailyTurnover(LocalDate day, Money total, Money patientPart, Money nhifPart, int invoices) {
    }

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final InvoiceRepository invoices;
    private final VisitRepository visits;
    private final DocumentNumbers numbers;
    private final PricingService pricing;
    private final DocumentRenderer renderer;
    private final AuditService audit;
    private final Clock clock;

    public BillingService(InvoiceRepository invoices, VisitRepository visits, DocumentNumbers numbers,
                          PricingService pricing, DocumentRenderer renderer, AuditService audit, Clock clock) {
        this.invoices = invoices;
        this.visits = visits;
        this.numbers = numbers;
        this.pricing = pricing;
        this.renderer = renderer;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Invoice invoice(Long visitId) {
        Visit visit = visits.findById(visitId)
                .orElseThrow(() -> new DomainRuleViolation("Визитата не е намерена"));
        if (!visit.isLocked()) {
            throw new DomainRuleViolation("Фактура се издава след приключване на визитата");
        }
        if (hasStandingInvoice(visit)) {
            throw new DomainRuleViolation("За тази визита вече има фактура");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        Invoice invoice = new Invoice(visit, numbers.next("INV", now.getYear()), now, null);
        var appointment = visit.getAppointment();
        for (PricingService.ServiceQuote line : pricing.quote(appointment.getPatient().getInsuranceStatus(),
                appointment.getService(), appointment.getStartsAt().toLocalDate())) {
            Quote quote = line.quote();
            invoice.addLine(line.service(), quote.price(), quote.patientPart(), quote.nhifPart());
        }
        Invoice saved = invoices.save(invoice);
        audit.record(AuditAction.CREATE, "Invoice", saved.getId(), appointment.getPatient().getId());
        return saved;
    }

    @Transactional
    public Invoice storno(Long invoiceId) {
        Invoice original = get(invoiceId);
        if (original.isStorno()) {
            throw new DomainRuleViolation("Сторно фактура не може да се сторнира");
        }
        if (invoices.existsByStornoOf(original)) {
            throw new DomainRuleViolation("Фактурата вече е сторнирана");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        Invoice storno = new Invoice(original.getVisit(), numbers.next("STR", now.getYear()), now, original);
        for (InvoiceLine line : original.getLines()) {
            storno.addLine(line.getService(), Money.ZERO.minus(line.getPrice()),
                    Money.ZERO.minus(line.getPatientPart()), Money.ZERO.minus(line.getNhifPart()));
        }
        Invoice saved = invoices.save(storno);
        audit.record(AuditAction.UPDATE, "Invoice", saved.getId(),
                original.getVisit().getAppointment().getPatient().getId());
        return saved;
    }

    /** Closed visits that have no invoice that still stands. */
    @Transactional(readOnly = true)
    public List<Visit> visitsWithoutInvoice() {
        return visits.findClosed().stream().filter(visit -> !hasStandingInvoice(visit)).toList();
    }

    /** Totals for a day. Storno invoices are included, so a cancelled invoice reduces the turnover. */
    @Transactional(readOnly = true)
    public DailyTurnover turnover(LocalDate day) {
        List<Invoice> issued = invoices.findIssuedBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay());
        Money total = Money.ZERO;
        Money patient = Money.ZERO;
        Money nhif = Money.ZERO;
        for (Invoice invoice : issued) {
            total = total.plus(invoice.getTotal());
            patient = patient.plus(invoice.getPatientPart());
            nhif = nhif.plus(invoice.getNhifPart());
        }
        return new DailyTurnover(day, total, patient, nhif, issued.size());
    }

    @Transactional(readOnly = true)
    public List<Invoice> issuedOn(LocalDate day) {
        return invoices.findIssuedBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    @Transactional(readOnly = true)
    public List<Invoice> invoicesOf(Visit visit) {
        return invoices.findByVisitOrderByIssuedAtAsc(visit);
    }

    /** The ids of the given invoices that can still be cancelled with a storno. */
    @Transactional(readOnly = true)
    public Set<Long> stornoable(List<Invoice> candidates) {
        return candidates.stream().filter(this::stands).map(Invoice::getId).collect(Collectors.toSet());
    }

    /** The invoice as a printed form. */
    @Transactional
    public byte[] pdf(Long invoiceId) {
        Invoice invoice = get(invoiceId);
        Patient patient = invoice.getVisit().getAppointment().getPatient();
        audit.record(AuditAction.READ, "Invoice", invoiceId, patient.getId());
        List<String> lines = new ArrayList<>();
        lines.add("Номер: " + invoice.getNumber());
        if (invoice.isStorno()) {
            lines.add("Сторнира фактура: " + invoice.getStornoOf().getNumber());
        }
        lines.add("Издадена на: " + invoice.getIssuedAt().format(WHEN));
        lines.add("Пациент: " + patient.fullName());
        lines.add("");
        for (InvoiceLine line : invoice.getLines()) {
            lines.add(line.getService().name() + ": " + line.getPrice()
                    + " (пациент " + line.getPatientPart() + ", НЗОК " + line.getNhifPart() + ")");
        }
        lines.add("");
        lines.add("Общо: " + invoice.getTotal());
        lines.add("Плаща НЗОК: " + invoice.getNhifPart());
        lines.add("Плаща пациентът: " + invoice.getPatientPart());
        return renderer.render(new PrintedForm(invoice.isStorno() ? "Сторно фактура" : "Фактура", lines));
    }

    @Transactional(readOnly = true)
    public Invoice get(Long invoiceId) {
        return invoices.findById(invoiceId)
                .orElseThrow(() -> new DomainRuleViolation("Фактурата не е намерена"));
    }

    private boolean stands(Invoice invoice) {
        return !invoice.isStorno() && !invoices.existsByStornoOf(invoice);
    }

    /** An invoice stands when it is not a storno and no storno has been issued for it. */
    private boolean hasStandingInvoice(Visit visit) {
        return invoices.findByVisitOrderByIssuedAtAsc(visit).stream()
                .anyMatch(this::stands);
    }
}
