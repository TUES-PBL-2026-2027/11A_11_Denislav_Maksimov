package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.repository.AppointmentRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Tells patients in the system, at 18:00, about their appointments on the next day.
 * The reminder is an in-system message; no e-mail or SMS is sent.
 */
@Service
public class ReminderService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final AppointmentRepository appointments;
    private final Notifier notifier;
    private final Clock clock;

    public ReminderService(AppointmentRepository appointments, Notifier notifier, Clock clock) {
        this.appointments = appointments;
        this.notifier = notifier;
        this.clock = clock;
    }

    @Scheduled(cron = "0 0 18 * * *")
    public void remindTomorrow() {
        remindFor(LocalDate.now(clock).plusDays(1));
    }

    /** Sends the reminders for one day and returns how many were sent. */
    @Transactional
    public int remindFor(LocalDate day) {
        List<Appointment> due = appointments.findByStartsAtBetween(day.atStartOfDay(), day.plusDays(1).atStartOfDay());
        int sent = 0;
        for (Appointment appointment : due) {
            var account = appointment.getPatient().getUserAccount();
            if (!appointment.getStatus().isActive() || account == null) {
                continue;
            }
            notifier.notify(account, "Напомняне: утре в " + appointment.getStartsAt().format(TIME)
                    + " имате час при д-р " + appointment.getDoctor().fullName()
                    + " (" + appointment.getService().name() + ").");
            sent++;
        }
        return sent;
    }
}
