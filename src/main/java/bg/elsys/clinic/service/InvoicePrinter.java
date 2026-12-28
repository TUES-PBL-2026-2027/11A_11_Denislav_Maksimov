package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.DateFormats;
import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.InvoiceLine;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays an invoice out as a printed form.
 */
@Component
class InvoicePrinter {

    private final DocumentRenderer renderer;

    InvoicePrinter(DocumentRenderer renderer) {
        this.renderer = renderer;
    }

    PrintedFile print(Invoice invoice) {
        String title = invoice.isStorno() ? "Сторно фактура" : "Фактура";
        return new PrintedFile(invoice.getNumber(), renderer.render(new PrintedForm(title, lines(invoice))));
    }

    private static List<String> lines(Invoice invoice) {
        List<String> lines = new ArrayList<>();
        lines.add("Номер: " + invoice.getNumber());
        if (invoice.isStorno()) {
            lines.add("Сторнира фактура: " + invoice.getStornoOf().getNumber());
        }
        lines.add("Издадена на: " + invoice.getIssuedAt().format(DateFormats.DATE_TIME));
        lines.add("Пациент: " + invoice.getVisit().getAppointment().getPatient().fullName());
        lines.add("");
        for (InvoiceLine line : invoice.getLines()) {
            lines.add(line.getService().name() + ": " + line.getPrice()
                    + " (пациент " + line.getPatientPart() + ", НЗОК " + line.getNhifPart() + ")");
        }
        lines.add("");
        lines.add("Общо: " + invoice.getTotal());
        lines.add("Плаща НЗОК: " + invoice.getNhifPart());
        lines.add("Плаща пациентът: " + invoice.getPatientPart());
        return lines;
    }
}
