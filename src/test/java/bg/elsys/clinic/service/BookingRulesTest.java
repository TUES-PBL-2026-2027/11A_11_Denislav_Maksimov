package bg.elsys.clinic.service;

import bg.elsys.clinic.SampleVisits;
import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.VisitRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BookingRulesTest {

    private static final LocalDateTime START = SampleVisits.START;

    private final ScheduleService schedule = mock(ScheduleService.class);
    private final VisitRepository visits = mock(VisitRepository.class);
    private final Staff doctor = SampleVisits.doctor(SampleVisits.DOCTOR_ID);
    private final Appointment appointment = SampleVisits.appointment();

    @Test
    void freeTimeInTheWorkingHoursIsAccepted() {
        doctorIs(true, true);

        assertThatCode(() -> book(START.minusMinutes(1))).doesNotThrowAnyException();
    }

    @Test
    void theMomentThatHasComeIsNoLongerInTheFuture() {
        doctorIs(true, true);

        assertThatThrownBy(() -> book(START)).isInstanceOf(DomainRuleViolation.class).hasMessageContaining("бъдещето");
    }

    @Test
    void takenTimeIsRefusedWithTheNearestFreeOnes() {
        doctorIs(true, false);
        when(schedule.nearestFreeSlots(any(), any(), any(), anyInt()))
                .thenReturn(List.of(START.plusMinutes(20), START.plusMinutes(40)));

        assertThatThrownBy(() -> book(START.minusDays(1))).isInstanceOf(DomainRuleViolation.class)
                .hasMessage("Часът е зает. Най-близките свободни часове: 03.12.2026 09:20, 03.12.2026 09:40");
    }

    @Test
    void timeOutsideTheWorkingHoursIsRefused() {
        doctorIs(false, true);

        assertThatThrownBy(() -> book(START.minusDays(1))).isInstanceOf(DomainRuleViolation.class)
                .hasMessageContaining("не работи").hasMessageContaining("Няма свободни часове");
    }

    @Test
    void pastAppointmentAndStartedExaminationCannotBeChanged() {
        assertThatCode(() -> at(START.minusMinutes(1)).requireNotStarted(appointment)).doesNotThrowAnyException();
        assertThatThrownBy(() -> at(START).requireNotStarted(appointment)).hasMessageContaining("минал");

        when(visits.findByAppointment(appointment)).thenReturn(Optional.of(SampleVisits.open()));
        assertThatThrownBy(() -> at(START.minusMinutes(1)).requireNotStarted(appointment))
                .isInstanceOf(DomainRuleViolation.class).hasMessageContaining("вече е започнал");
    }

    @Test
    void appointmentIsMissedOnlyAfterItsTimeHasCome() {
        assertThatThrownBy(() -> at(START.minusMinutes(1)).requireMissed(appointment))
                .isInstanceOf(DomainRuleViolation.class);
        assertThatCode(() -> at(START).requireMissed(appointment)).doesNotThrowAnyException();
    }

    private void doctorIs(boolean working, boolean free) {
        when(schedule.withinWorkingHours(any(), any(), any())).thenReturn(working);
        when(schedule.isFree(any(), any(), any(), anyLong())).thenReturn(free);
    }

    private void book(LocalDateTime now) {
        at(now).requireBookable(doctor, SampleVisits.CONSULTATION, START, AppointmentRepository.NO_APPOINTMENT);
    }

    private BookingRules at(LocalDateTime now) {
        return new BookingRules(schedule, visits, SampleVisits.clockAt(now));
    }
}
