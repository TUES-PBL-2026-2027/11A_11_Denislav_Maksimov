package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.DateFormats;
import bg.elsys.clinic.domain.Prescription;
import bg.elsys.clinic.domain.PrescriptionItem;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays a prescription out as the paper form the patient takes to the pharmacy.
 */
@Component
class PrescriptionPrinter {

    private final DocumentRenderer renderer;

    PrescriptionPrinter(DocumentRenderer renderer) {
        this.renderer = renderer;
    }

    PrintedFile print(Prescription prescription) {
        return new PrintedFile(prescription.getNumber(),
                renderer.render(new PrintedForm("Рецепта", lines(prescription))));
    }

    private static List<String> lines(Prescription prescription) {
        Appointment appointment = prescription.getVisit().getAppointment();
        List<String> lines = new ArrayList<>();
        lines.add("Номер: " + prescription.getNumber());
        lines.add("Издадена на: " + prescription.getIssuedOn().format(DateFormats.DATE));
        lines.add("Пациент: " + appointment.getPatient().fullName());
        lines.add("Лекар: д-р " + appointment.getDoctor().fullName());
        List<PrescriptionItem> items = prescription.getItems();
        for (int index = 0; index < items.size(); index++) {
            lines.addAll(itemLines(index + 1, items.get(index)));
        }
        lines.addAll(List.of("", "", "Подпис на лекаря: ____________________"));
        return lines;
    }

    private static List<String> itemLines(int position, PrescriptionItem item) {
        return List.of("",
                position + ". " + item.getMedicine().getName() + " (" + item.getMedicine().getActiveSubstance() + ")",
                "    " + item.getDose() + ", " + times(item.getTimesPerDay()) + " на ден, "
                        + days(item.getDurationDays()));
    }

    private static String times(int count) {
        return count == 1 ? "1 път" : count + " пъти";
    }

    private static String days(int count) {
        return count == 1 ? "1 ден" : count + " дни";
    }
}
