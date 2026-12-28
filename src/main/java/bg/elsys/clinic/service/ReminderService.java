package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.repository.AppointmentRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Tells patients in the system, at 18:00, about their appointments on the next day. If the program was
 * not running at that time, the missed reminders are sent when it starts. Nobody is reminded twice.
 * The reminder is an in-system message; no e-mail or SMS is sent.
 */
@Service
public class ReminderService {

    static final int REMINDER_HOUR = 18;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final AppointmentRepository appointments;
    private final Notifier notifier;
    private final Clock clock;

    public ReminderService(AppointmentRepository appointments, Notifier notifier, Clock clock) {
        this.appointments = appointments;
        this.notifier = notifier;
        this.clock = clock;
    }

    /** From 18:00 on tomorrow's patients are reminded; before that, today's, if they were missed last night. */
    @Scheduled(cron = "0 0 " + REMINDER_HOUR + " * * *")
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void remindDue() {
        LocalDateTime now = LocalDateTime.now(clock);
        remindFor(now.getHour() >= REMINDER_HOUR ? now.toLocalDate().plusDays(1) : now.toLocalDate());
    }

    /** Sends the reminders for one day and returns how many were sent. */
    @Transactional
    public int remindFor(LocalDate day) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Appointment> due = appointments.findByStartsAtBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay());
        int sent = 0;
        for (Appointment appointment : due) {
            var account = appointment.getPatient().getUserAccount();
            if (!appointment.getStatus().isActive() || account == null || appointment.isReminded()
                    || !appointment.getStartsAt().isAfter(now)) {
                continue;
            }
            notifier.notify(account, "Напомняне: на " + day.format(DATE) + " в "
                    + appointment.getStartsAt().format(TIME)
                    + " имате час при д-р " + appointment.getDoctor().fullName()
                    + " (" + appointment.getService().name() + ").");
            appointment.markReminded(now);
            sent++;
        }
        return sent;
    }
}
