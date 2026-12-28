package bg.elsys.clinic.service;

import bg.elsys.clinic.SampleVisits;
import bg.elsys.clinic.domain.Allergy;
import bg.elsys.clinic.domain.DrugInteraction;
import bg.elsys.clinic.domain.Medicine;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Prescription;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.repository.DrugInteractionRepository;
import bg.elsys.clinic.repository.PrescriptionRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PrescriptionWarningsTest {

    private static final LocalDate TODAY = SampleVisits.START.toLocalDate();

    private final MedicalProfileService profiles = mock(MedicalProfileService.class);
    private final PrescriptionRepository prescriptions = mock(PrescriptionRepository.class);
    private final DrugInteractionRepository interactions = mock(DrugInteractionRepository.class);
    private final PrescriptionWarnings warnings = new PrescriptionWarnings(profiles, prescriptions, interactions,
            SampleVisits.clockAt(SampleVisits.START));

    private final Patient patient = SampleVisits.patient();
    private final Medicine aspirin = medicine(1, "Аспирин", "ацетилсалицилова киселина");
    private final Medicine warfarin = medicine(2, "Варфарин", "варфарин натрий");
    private final Medicine vitamin = medicine(3, "Витамин C", "аскорбинова киселина");

    @Test
    void allergyIsFoundBySubstanceAndByNameWhateverTheCase() {
        when(profiles.allergiesOf(patient)).thenReturn(List.of(
                new Allergy(patient, "Ацетилсалицилова киселина", Severity.HIGH),
                new Allergy(patient, "варфарин", Severity.LOW)));

        assertThat(warnings.about(List.of(aspirin, vitamin), patient)).singleElement().asString()
                .contains("Аспирин", "тежка");
        assertThat(warnings.about(List.of(warfarin), patient)).hasSize(1);
    }

    @Test
    void medicineThePatientStillTakesIsCheckedToo() {
        when(interactions.findAmong(anyList())).thenReturn(List.of());
        when(interactions.findAmong(argThat(all -> all != null && all.containsAll(List.of(aspirin, warfarin)))))
                .thenReturn(List.of(new DrugInteraction(aspirin, warfarin, "кървене")));

        takenSince(TODAY.minusDays(3));
        assertThat(warnings.about(List.of(aspirin), patient)).singleElement().asString().contains("кървене");

        takenSince(TODAY.minusDays(30));
        assertThat(warnings.about(List.of(aspirin), patient)).isEmpty();
    }

    @Test
    void twoEarlierMedicinesAreNotReportedAgain() {
        when(interactions.findAmong(anyList())).thenReturn(List.of(new DrugInteraction(aspirin, warfarin, "кървене")));

        assertThat(warnings.about(List.of(vitamin), patient)).isEmpty();
    }

    /** Warfarin for seven days from the given day. */
    private void takenSince(LocalDate day) {
        Prescription earlier = new Prescription(SampleVisits.open(), "RX-1", day);
        earlier.addItem(warfarin, "1 таблетка", 1, 7);
        when(prescriptions.findByPatient(patient)).thenReturn(List.of(earlier));
    }

    private static Medicine medicine(long id, String name, String substance) {
        return SampleVisits.withId(new Medicine(name, substance), id);
    }
}
