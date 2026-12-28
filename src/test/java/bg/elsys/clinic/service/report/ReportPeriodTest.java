package bg.elsys.clinic.service.report;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReportPeriodTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

    @Test
    void bothDaysAreInsideThePeriod() {
        ReportPeriod oneDay = new ReportPeriod(TODAY, TODAY);

        assertThat(oneDay.start()).isEqualTo(TODAY.atStartOfDay());
        assertThat(oneDay.end()).isEqualTo(TODAY.plusDays(1).atStartOfDay());
        assertThat(oneDay.label()).isEqualTo("28.12.2026 – 28.12.2026");
    }

    @Test
    void missingDaysMeanFromTheStartOfTheMonthUntilToday() {
        assertThat(ReportPeriod.orThisMonth(null, null, TODAY))
                .isEqualTo(new ReportPeriod(LocalDate.of(2026, 12, 1), TODAY));
        assertThat(ReportPeriod.orThisMonth(LocalDate.of(2026, 1, 5), null, TODAY).from())
                .isEqualTo(LocalDate.of(2026, 1, 5));
    }

    @Test
    void reversedDaysAreRefused() {
        assertThatThrownBy(() -> new ReportPeriod(TODAY, TODAY.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("преди началната");
    }

    @Test
    void fiveYearsAreAllowedAndOneDayMoreIsNot() {
        assertThat(new ReportPeriod(TODAY.minusYears(5), TODAY).from()).isEqualTo(TODAY.minusYears(5));
        assertThatThrownBy(() -> new ReportPeriod(TODAY.minusYears(5).minusDays(1), TODAY))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("5 години");
    }
}
