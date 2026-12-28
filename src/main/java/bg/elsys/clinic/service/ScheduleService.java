package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.ServiceItem;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.UnavailabilityRepository;
import bg.elsys.clinic.repository.WorkingHoursRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Works out when a doctor is free. A slot is free when it is inside the doctor's working hours,
 * no active appointment overlaps it and the doctor is not on leave.
 */
@Service
public class ScheduleService {

    /** How many days ahead are searched when suggesting another time. */
    static final int SEARCH_DAYS = 14;

    private final WorkingHoursRepository workingHours;
    private final UnavailabilityRepository unavailability;
    private final AppointmentRepository appointments;
    private final Clock clock;

    public ScheduleService(WorkingHoursRepository workingHours, UnavailabilityRepository unavailability,
                           AppointmentRepository appointments, Clock clock) {
        this.workingHours = workingHours;
        this.unavailability = unavailability;
        this.appointments = appointments;
        this.clock = clock;
    }

    /** The start times of free slots on one day. Slots are as long as the service. */
    @Transactional(readOnly = true)
    public List<LocalDateTime> freeSlots(Staff doctor, ServiceItem service, LocalDate day) {
        Optional<WorkingHours> hours = workingHours.findByStaffAndDayOfWeek(doctor, day.getDayOfWeek());
        if (hours.isEmpty()) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime dayStart = day.atTime(hours.get().getStartTime());
        LocalDateTime dayEnd = day.atTime(hours.get().getEndTime());
        int length = service.durationMinutes();
        List<LocalDateTime> slots = new ArrayList<>();
        LocalDateTime start = dayStart;
        LocalDateTime end = start.plusMinutes(length);
        while (!end.isAfter(dayEnd)) {
            if (start.isAfter(now) && isFree(doctor, start, end, AppointmentRepository.NO_APPOINTMENT)) {
                slots.add(start);
            }
            start = end;
            end = start.plusMinutes(length);
        }
        return List.copyOf(slots);
    }

    /** The free times closest to the wanted one, searched over the next {@value #SEARCH_DAYS} days. */
    @Transactional(readOnly = true)
    public List<LocalDateTime> nearestFreeSlots(Staff doctor, ServiceItem service,
                                                LocalDateTime wanted, int count) {
        List<LocalDateTime> candidates = new ArrayList<>();
        LocalDate first = wanted.toLocalDate();
        for (int offset = 0; offset <= SEARCH_DAYS; offset++) {
            candidates.addAll(freeSlots(doctor, service, first.plusDays(offset)));
        }
        return candidates.stream()
                .sorted(Comparator.comparingLong(slot -> Math.abs(Duration.between(wanted, slot).toSeconds())))
                .limit(count)
                .toList();
    }

    /** True when no active appointment and no absence overlaps [start, end). */
    @Transactional(readOnly = true)
    public boolean isFree(Staff doctor, LocalDateTime start, LocalDateTime end, long excludedAppointmentId) {
        return appointments.findActiveOverlapping(doctor, start, end, excludedAppointmentId).isEmpty()
                && unavailability.findOverlapping(doctor, start, end).isEmpty();
    }

    /** True when the whole period [start, end) lies inside one day of the doctor's working hours. */
    @Transactional(readOnly = true)
    public boolean withinWorkingHours(Staff doctor, LocalDateTime start, LocalDateTime end) {
        if (!end.toLocalDate().equals(start.toLocalDate())) {
            return false;
        }
        return workingHours.findByStaffAndDayOfWeek(doctor, start.getDayOfWeek())
                .filter(hours -> !start.toLocalTime().isBefore(hours.getStartTime())
                        && !end.toLocalTime().isAfter(hours.getEndTime()))
                .isPresent();
    }
}
