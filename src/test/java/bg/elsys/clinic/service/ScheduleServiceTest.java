package bg.elsys.clinic.service;

import bg.elsys.clinic.SampleVisits;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Unavailability;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.UnavailabilityRepository;
import bg.elsys.clinic.repository.WorkingHoursRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** A doctor who works on Thursdays from 9:00 to 10:10, and a service of 20 minutes. */
class ScheduleServiceTest {

    private static final LocalDate THURSDAY = SampleVisits.START.toLocalDate();

    private final WorkingHoursRepository workingHours = mock(WorkingHoursRepository.class);
    private final UnavailabilityRepository unavailability = mock(UnavailabilityRepository.class);
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final Staff doctor = SampleVisits.doctor(SampleVisits.DOCTOR_ID);

    @BeforeEach
    void worksOnThursdays() {
        when(workingHours.findByStaffAndDayOfWeek(doctor, DayOfWeek.THURSDAY)).thenReturn(Optional.of(
                new WorkingHours(doctor, DayOfWeek.THURSDAY, LocalTime.of(9, 0), LocalTime.of(10, 10))));
    }

    @Test
    void lastSlotMustEndBeforeTheDoctorLeaves() {
        assertThat(slots(THURSDAY.minusDays(1).atStartOfDay())).containsExactly(at(9, 0), at(9, 20), at(9, 40));
    }

    @Test
    void slotsThatHaveBegunAreNotOffered() {
        assertThat(slots(at(9, 20))).containsExactly(at(9, 40));
    }

    @Test
    void absenceTakesItsSlotsAway() {
        when(unavailability.findOverlapping(any(), eq(at(9, 20)), eq(at(9, 40))))
                .thenReturn(List.of(new Unavailability(doctor, at(9, 25), at(9, 30), "среща")));

        assertThat(slots(THURSDAY.atStartOfDay())).containsExactly(at(9, 0), at(9, 40));
    }

    @Test
    void dayOffHasNoSlots() {
        assertThat(service(THURSDAY.atStartOfDay()).freeSlots(doctor, SampleVisits.CONSULTATION, THURSDAY.plusDays(1)))
                .isEmpty();
    }

    @Test
    void nearestSlotsMayComeFromTheNextWeek() {
        assertThat(service(at(9, 20)).nearestFreeSlots(doctor, SampleVisits.CONSULTATION, at(9, 20), 2))
                .containsExactly(at(9, 40), at(9, 0).plusWeeks(1));
    }

    @Test
    void workingHoursIncludeTheirEndButNotAMinuteMore() {
        ScheduleService service = service(THURSDAY.atStartOfDay());

        assertThat(service.withinWorkingHours(doctor, at(9, 50), at(10, 10))).isTrue();
        assertThat(service.withinWorkingHours(doctor, at(9, 51), at(10, 11))).isFalse();
        assertThat(service.withinWorkingHours(doctor, at(23, 50), at(23, 50).plusMinutes(20))).isFalse();
    }

    private List<LocalDateTime> slots(LocalDateTime now) {
        return service(now).freeSlots(doctor, SampleVisits.CONSULTATION, THURSDAY);
    }

    private ScheduleService service(LocalDateTime now) {
        return new ScheduleService(workingHours, unavailability, appointments, SampleVisits.clockAt(now));
    }

    private static LocalDateTime at(int hour, int minute) {
        return THURSDAY.atTime(hour, minute);
    }
}
