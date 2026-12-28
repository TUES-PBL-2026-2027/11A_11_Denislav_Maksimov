package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.DateFormats;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.ServiceItem;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Decides when an appointment may be made or changed. A refusal says what to do instead.
 */
@Component
class BookingRules {

    private static final int SUGGESTION_COUNT = 3;

    private final ScheduleService schedule;
    private final VisitRepository visits;
    private final Clock clock;

    BookingRules(ScheduleService schedule, VisitRepository visits, Clock clock) {
        this.schedule = schedule;
        this.visits = visits;
        this.clock = clock;
    }

    /**
     * Refuses a time in the past, outside the working hours, or already taken.
     *
     * @param excludedId the appointment that is being moved and does not stand in its own way
     */
    void requireBookable(Staff doctor, ServiceItem service, LocalDateTime start, long excludedId) {
        if (!start.isAfter(now())) {
            throw new DomainRuleViolation("Часът трябва да е в бъдещето");
        }
        LocalDateTime end = start.plusMinutes(service.durationMinutes());
        if (!schedule.withinWorkingHours(doctor, start, end)) {
            throw new DomainRuleViolation("Лекарят не работи в този час." + suggestions(doctor, service, start));
        }
        if (!schedule.isFree(doctor, start, end, excludedId)) {
            throw new DomainRuleViolation("Часът е зает." + suggestions(doctor, service, start));
        }
    }

    /** A past appointment, or one whose examination has begun, can no longer be moved or cancelled. */
    void requireNotStarted(Appointment appointment) {
        if (!appointment.getStartsAt().isAfter(now())) {
            throw new DomainRuleViolation("Часът вече е минал и не може да се променя");
        }
        requireNoVisit(appointment);
    }

    /** Only an appointment whose time has come, and which has no examination, can be marked as missed. */
    void requireMissed(Appointment appointment) {
        if (appointment.getStartsAt().isAfter(now())) {
            throw new DomainRuleViolation("Неявяване се отбелязва след началото на часа. Преди това часът се отменя.");
        }
        requireNoVisit(appointment);
    }

    private void requireNoVisit(Appointment appointment) {
        if (visits.findByAppointment(appointment).isPresent()) {
            throw new DomainRuleViolation("Прегледът по този час вече е започнал");
        }
    }

    private String suggestions(Staff doctor, ServiceItem service, LocalDateTime wanted) {
        List<LocalDateTime> nearest = schedule.nearestFreeSlots(doctor, service, wanted, SUGGESTION_COUNT);
        if (nearest.isEmpty()) {
            return " Няма свободни часове през следващите дни.";
        }
        return " Най-близките свободни часове: " + nearest.stream()
                .map(slot -> slot.format(DateFormats.DATE_TIME))
                .collect(Collectors.joining(", "));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
