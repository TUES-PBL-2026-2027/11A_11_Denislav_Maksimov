package bg.elsys.clinic.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VisitLockTest {

    @Test
    void visitCannotBeClosedWithoutDiagnosis() {
        Visit visit = openVisit();
        assertThatThrownBy(() -> visit.close(LocalDateTime.of(2026, 12, 3, 9, 30)))
                .isInstanceOf(DomainRuleViolation.class)
                .hasMessageContaining("диагноза");
        assertThat(visit.isLocked()).isFalse();
    }

    @Test
    void closedVisitRefusesChangesAndCannotBeClosedTwice() {
        Visit visit = openVisit();
        visit.updateExamination("болка", new Icd10Code("R51", "Главоболие"), null, null);
        visit.close(LocalDateTime.of(2026, 12, 3, 9, 30));

        assertThat(visit.isLocked()).isTrue();
        assertThatThrownBy(() -> visit.updateExamination("друго", null, null, null))
                .isInstanceOf(DomainRuleViolation.class);
        assertThatThrownBy(() -> visit.close(LocalDateTime.of(2026, 12, 3, 9, 40)))
                .isInstanceOf(DomainRuleViolation.class);
    }

    private static Visit openVisit() {
        Staff doctor = new Staff(new UserAccount("doc-lock", "hash", Role.DOCTOR), "А", "Б", null, "0888", null);
        Patient patient = new Patient("enc", "hmac-lock", "В", "Г", "0888", InsuranceStatus.UNINSURED);
        Appointment appointment = Appointment.book(patient, doctor, new MedicalService("L-1", "Прегледа", 20, 0),
                LocalDateTime.of(2026, 12, 3, 9, 0));
        appointment.confirm();
        return new Visit(appointment);
    }
}
