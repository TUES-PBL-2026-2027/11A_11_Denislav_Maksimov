package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Allergy;
import bg.elsys.clinic.domain.DrugInteraction;
import bg.elsys.clinic.domain.Medicine;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.PrescriptionItem;
import bg.elsys.clinic.repository.DrugInteractionRepository;
import bg.elsys.clinic.repository.PrescriptionRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Finds what the doctor should know before giving medicines to a patient.
 */
@Component
class PrescriptionWarnings {

    private final MedicalProfileService profiles;
    private final PrescriptionRepository prescriptions;
    private final DrugInteractionRepository interactions;
    private final Clock clock;

    PrescriptionWarnings(MedicalProfileService profiles, PrescriptionRepository prescriptions,
                         DrugInteractionRepository interactions, Clock clock) {
        this.profiles = profiles;
        this.prescriptions = prescriptions;
        this.interactions = interactions;
        this.clock = clock;
    }

    /** The warnings in Bulgarian: first the allergies, then the interactions. Empty when there is no danger. */
    List<String> about(List<Medicine> chosen, Patient patient) {
        return Stream.concat(
                allergyWarnings(chosen, profiles.allergiesOf(patient)),
                interactionWarnings(chosen, patient)).toList();
    }

    private static Stream<String> allergyWarnings(List<Medicine> chosen, List<Allergy> allergies) {
        return chosen.stream().flatMap(medicine -> allergies.stream()
                .filter(allergy -> matches(allergy.getSubstance(), medicine.getActiveSubstance())
                        || matches(allergy.getSubstance(), medicine.getName()))
                .map(allergy -> "Алергия към „" + allergy.getSubstance() + "“: препаратът „" + medicine.getName()
                        + "“ може да предизвика реакция (тежест: " + allergy.getSeverity().label() + ")."));
    }

    /**
     * Checks the new medicines against each other and against those the patient is still taking. Two medicines
     * that were both prescribed earlier are left out, because the doctor was warned about them then.
     */
    private Stream<String> interactionWarnings(List<Medicine> chosen, Patient patient) {
        List<Medicine> all = new ArrayList<>(chosen);
        all.addAll(stillTakenBy(patient));
        List<Long> chosenIds = chosen.stream().map(Medicine::getId).toList();
        return interactions.findAmong(all).stream()
                .filter(interaction -> chosenIds.contains(interaction.getMedicineA().getId())
                        || chosenIds.contains(interaction.getMedicineB().getId()))
                .map(PrescriptionWarnings::text);
    }

    private List<Medicine> stillTakenBy(Patient patient) {
        LocalDate today = LocalDate.now(clock);
        return prescriptions.findByPatient(patient).stream()
                .flatMap(earlier -> earlier.getItems().stream())
                .filter(item -> item.isTakenOn(today))
                .map(PrescriptionItem::getMedicine)
                .toList();
    }

    private static String text(DrugInteraction interaction) {
        return "Взаимодействие между „" + interaction.getMedicineA().getName() + "“ и „"
                + interaction.getMedicineB().getName() + "“: " + interaction.getWarning();
    }

    private static boolean matches(String allergySubstance, String medicineText) {
        String allergy = allergySubstance.toLowerCase(Locale.ROOT);
        String medicine = medicineText.toLowerCase(Locale.ROOT);
        return medicine.contains(allergy) || allergy.contains(medicine);
    }
}
