package bg.elsys.clinic.service;

import bg.elsys.clinic.SampleVisits;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Icd10Code;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.VisitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VisitAccessTest {

    private static final long VISIT_ID = 21L;

    private final VisitRepository visits = mock(VisitRepository.class);
    private final StaffService staff = mock(StaffService.class);
    private final VisitAccess access = new VisitAccess(visits, staff);
    private final Visit visit = SampleVisits.open();

    @BeforeEach
    void twoDoctorsAndOneVisit() {
        when(visits.findById(VISIT_ID)).thenReturn(Optional.of(visit));
        when(staff.getByUsername("own")).thenReturn(SampleVisits.doctor(SampleVisits.DOCTOR_ID));
        when(staff.getByUsername("other")).thenReturn(SampleVisits.doctor(SampleVisits.DOCTOR_ID + 1));
    }

    @Test
    void onlyTheDoctorOfTheVisitGetsIt() {
        assertThat(access.ofDoctor(VISIT_ID, "own")).isSameAs(visit);
        assertThatThrownBy(() -> access.ofDoctor(VISIT_ID, "other")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void missingVisitIsReported() {
        assertThatThrownBy(() -> access.ofDoctor(404L, "own"))
                .isInstanceOf(DomainRuleViolation.class).hasMessageContaining("не е намерена");
    }

    @Test
    void closedVisitCanBeReadButNotChanged() {
        assertThat(access.openOfDoctor(VISIT_ID, "own")).isSameAs(visit);
        visit.updateExamination(null, new Icd10Code("R51", "Главоболие"), null, null);
        visit.close(SampleVisits.START.plusMinutes(20));

        assertThat(access.ofDoctor(VISIT_ID, "own")).isSameAs(visit);
        assertThatThrownBy(() -> access.openOfDoctor(VISIT_ID, "own")).isInstanceOf(DomainRuleViolation.class);
    }

    @Test
    void onlyThePatientOfTheAppointmentIsLetIn() {
        assertThatCode(() -> access.requirePatient(visit.getAppointment(), SampleVisits.PATIENT_ID))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> access.requirePatient(visit.getAppointment(), SampleVisits.PATIENT_ID + 1))
                .isInstanceOf(AccessDeniedException.class);
    }
}
