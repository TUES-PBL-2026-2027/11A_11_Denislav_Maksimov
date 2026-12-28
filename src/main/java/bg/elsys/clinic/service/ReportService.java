package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AppointmentStatus;
import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Unavailability;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.InvoiceRepository;
import bg.elsys.clinic.repository.StaffRepository;
import bg.elsys.clinic.repository.UnavailabilityRepository;
import bg.elsys.clinic.repository.VisitRepository;
import bg.elsys.clinic.repository.WorkingHoursRepository;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Management reports. Each report is built as plain rows; the exporter for the chosen format writes them.
 */
@Service
public class ReportService {

    private static final int MAX_YEARS = 5;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final Set<AppointmentStatus> TAKES_TIME =
            EnumSet.of(AppointmentStatus.BOOKED, AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED);

    private final AppointmentRepository appointments;
    private final StaffRepository staff;
    private final WorkingHoursRepository workingHours;
    private final UnavailabilityRepository unavailability;
    private final VisitRepository visits;
    private final InvoiceRepository invoices;
    private final Map<ReportFormat, ReportExporter> exporters;

    public ReportService(AppointmentRepository appointments, StaffRepository staff,
                         WorkingHoursRepository workingHours, UnavailabilityRepository unavailability,
                         VisitRepository visits, InvoiceRepository invoices, List<ReportExporter> exporters) {
        this.appointments = appointments;
        this.staff = staff;
        this.workingHours = workingHours;
        this.unavailability = unavailability;
        this.visits = visits;
        this.invoices = invoices;
        this.exporters = new EnumMap<>(ReportFormat.class);
        for (ReportExporter exporter : exporters) {
            this.exporters.put(exporter.format(), exporter);
        }
    }

    @Transactional(readOnly = true)
    public Report visitsPerDoctor(LocalDate from, LocalDate to) {
        requirePeriod(from, to);
        Map<String, Long> counts = startedBetween(from, to).stream()
                .collect(Collectors.groupingBy(v -> v.getAppointment().getDoctor().fullName(), TreeMap::new,
                        Collectors.counting()));
        List<List<String>> rows = counts.entrySet().stream()
                .map(e -> List.of(e.getKey(), String.valueOf(e.getValue())))
                .toList();
        return new Report("Визити по лекари " + period(from, to), List.of("Лекар", "Брой визити"), rows);
    }

    @Transactional(readOnly = true)
    public Report topDiagnoses(LocalDate from, LocalDate to, int limit) {
        requirePeriod(from, to);
        Map<String, Long> counts = startedBetween(from, to).stream()
                .filter(v -> v.getDiagnosis() != null)
                .collect(Collectors.groupingBy(v -> v.getDiagnosis().getCode() + " " + v.getDiagnosis().getName(),
                        Collectors.counting()));
        List<List<String>> rows = counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(e -> List.of(e.getKey(), String.valueOf(e.getValue())))
                .toList();
        return new Report("Най-чести диагнози " + period(from, to), List.of("Диагноза (МКБ-10)", "Брой"), rows);
    }

    /** How much of each doctor's working time was booked. Absences are taken out of the working time. */
    @Transactional(readOnly = true)
    public Report workload(LocalDate from, LocalDate to) {
        requirePeriod(from, to);
        Map<Long, List<Appointment>> booked = appointments.findByStatusInAndStartsAtBetween(TAKES_TIME,
                        from.atStartOfDay(), to.plusDays(1).atStartOfDay().minusNanos(1000)).stream()
                .collect(Collectors.groupingBy(a -> a.getDoctor().getId()));
        List<List<String>> rows = new ArrayList<>();
        for (Staff doctor : staff.findActiveByRole(Role.DOCTOR)) {
            List<Appointment> own = booked.getOrDefault(doctor.getId(), List.of());
            long bookedMinutes = own.stream()
                    .mapToLong(a -> Duration.between(a.getStartsAt(), a.getEndsAt()).toMinutes()).sum();
            long workingMinutes = workingMinutes(doctor, from, to);
            rows.add(List.of(doctor.fullName(), String.valueOf(own.size()), hours(bookedMinutes),
                    hours(workingMinutes),
                    workingMinutes == 0 ? "—" : Math.round(100.0 * bookedMinutes / workingMinutes) + "%"));
        }
        return new Report("Натовареност на лекарите " + period(from, to),
                List.of("Лекар", "Часове за прием", "Заето време (ч.)", "Работно време (ч.)", "Натовареност"), rows);
    }

    private long workingMinutes(Staff doctor, LocalDate from, LocalDate to) {
        Map<DayOfWeek, WorkingHours> week = workingHours.findByStaff(doctor).stream()
                .collect(Collectors.toMap(WorkingHours::getDayOfWeek, hours -> hours));
        List<Unavailability> absences = unavailability.findOverlapping(doctor, from.atStartOfDay(),
                to.plusDays(1).atStartOfDay());
        long minutes = 0;
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            WorkingHours hours = week.get(day.getDayOfWeek());
            if (hours == null) {
                continue;
            }
            // minute by minute, so that absences that overlap each other are not taken out twice
            for (LocalDateTime minute = day.atTime(hours.getStartTime());
                    minute.isBefore(day.atTime(hours.getEndTime())); minute = minute.plusMinutes(1)) {
                LocalDateTime start = minute;
                if (absences.stream().noneMatch(absence -> absence.overlaps(start, start.plusMinutes(1)))) {
                    minutes++;
                }
            }
        }
        return minutes;
    }

    private static String hours(long minutes) {
        return String.format(Locale.forLanguageTag("bg"), "%.1f", minutes / 60.0);
    }

    private static void requirePeriod(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("Крайната дата не може да е преди началната");
        }
        if (from.plusYears(MAX_YEARS).isBefore(to)) {
            throw new IllegalArgumentException("Периодът може да е най-много " + MAX_YEARS + " години");
        }
    }

    private static String period(LocalDate from, LocalDate to) {
        return from.format(DATE) + " – " + to.format(DATE);
    }

    /** Net invoiced amounts per day; storno invoices reduce the day they were issued. */
    @Transactional(readOnly = true)
    public Report revenue(LocalDate from, LocalDate to) {
        requirePeriod(from, to);
        List<Invoice> issued = invoices.findIssuedBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
        Map<LocalDate, Money[]> perDay = new TreeMap<>();
        for (Invoice invoice : issued) {
            Money[] sums = perDay.computeIfAbsent(invoice.getIssuedAt().toLocalDate(),
                    d -> new Money[]{Money.ZERO, Money.ZERO, Money.ZERO});
            sums[0] = sums[0].plus(invoice.getTotal());
            sums[1] = sums[1].plus(invoice.getPatientPart());
            sums[2] = sums[2].plus(invoice.getNhifPart());
        }
        List<List<String>> rows = perDay.entrySet().stream()
                .map(e -> List.of(e.getKey().format(DATE), e.getValue()[0].toString(),
                        e.getValue()[1].toString(), e.getValue()[2].toString()))
                .toList();
        return new Report("Приходи " + period(from, to),
                List.of("Ден", "Общо", "Платено от пациенти", "Платено от НЗОК"), rows);
    }

    public byte[] export(Report report, ReportFormat format) {
        ReportExporter exporter = exporters.get(format);
        if (exporter == null) {
            throw new IllegalArgumentException("Няма изнасяне във формат " + format);
        }
        return exporter.export(report);
    }

    private List<Visit> startedBetween(LocalDate from, LocalDate to) {
        return visits.findStartedBetween(from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }
}
