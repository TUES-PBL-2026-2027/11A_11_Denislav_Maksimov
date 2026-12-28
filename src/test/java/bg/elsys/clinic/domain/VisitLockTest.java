package bg.elsys.clinic.domain;

import bg.elsys.clinic.SampleVisits;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VisitLockTest {

    @Test
    void visitCannotBeClosedWithoutDiagnosis() {
        Visit visit = SampleVisits.open();
        assertThatThrownBy(() -> visit.close(LocalDateTime.of(2026, 12, 3, 9, 30)))
                .isInstanceOf(DomainRuleViolation.class)
                .hasMessageContaining("диагноза");
        assertThat(visit.isLocked()).isFalse();
    }

    @Test
    void closedVisitRefusesChangesAndCannotBeClosedTwice() {
        Visit visit = SampleVisits.open();
        visit.updateExamination("болка", new Icd10Code("R51", "Главоболие"), null, null);
        visit.close(LocalDateTime.of(2026, 12, 3, 9, 30));

        assertThat(visit.isLocked()).isTrue();
        assertThatThrownBy(() -> visit.updateExamination("друго", null, null, null))
                .isInstanceOf(DomainRuleViolation.class);
        assertThatThrownBy(() -> visit.close(LocalDateTime.of(2026, 12, 3, 9, 40)))
                .isInstanceOf(DomainRuleViolation.class);
    }
}
