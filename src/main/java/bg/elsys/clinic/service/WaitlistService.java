package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.WaitlistEntry;
import bg.elsys.clinic.repository.WaitlistRepository;
import bg.elsys.clinic.service.event.AppointmentCancelled;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Patients who want a doctor on a given day. When an appointment on that day is cancelled, the waiting
 * patients are told in the system.
 */
@Service
public class WaitlistService {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final WaitlistRepository waitlist;
    private final StaffService staff;
    private final Notifier notifier;
    private final Clock clock;

    public WaitlistService(WaitlistRepository waitlist, StaffService staff, Notifier notifier, Clock clock) {
        this.waitlist = waitlist;
        this.staff = staff;
        this.notifier = notifier;
        this.clock = clock;
    }

    @Transactional
    public WaitlistEntry join(Patient patient, Long doctorId, LocalDate desiredDate) {
        LocalDate today = LocalDate.now(clock);
        if (desiredDate == null || desiredDate.isBefore(today)) {
            throw new DomainRuleViolation("Изберете дата, която не е в миналото");
        }
        Staff doctor = staff.get(doctorId);
        if (waitlist.existsByPatientAndDoctorAndDesiredDateAndNotifiedAtIsNull(patient, doctor, desiredDate)) {
            throw new DomainRuleViolation("Вече има запис в списъка за чакане за този лекар и ден");
        }
        return waitlist.save(new WaitlistEntry(patient, doctor, desiredDate, LocalDateTime.now(clock)));
    }

    /** The patient's entries, the latest wanted day first. */
    @Transactional(readOnly = true)
    public List<WaitlistEntry> entriesOf(Patient patient) {
        return waitlist.findByPatientOrderByDesiredDateDesc(patient);
    }

    @EventListener
    @Transactional
    public void onAppointmentCancelled(AppointmentCancelled event) {
        LocalDate day = event.startsAt().toLocalDate();
        Staff doctor = staff.get(event.doctorId());
        List<WaitlistEntry> waiting = waitlist.findByDoctorAndNotifiedAtIsNullOrderByCreatedAtAsc(doctor);
        LocalDateTime now = LocalDateTime.now(clock);
        for (WaitlistEntry entry : waiting) {
            if (!entry.getDesiredDate().equals(day)) {
                continue;
            }
            var account = entry.getPatient().getUserAccount();
            if (account != null) {
                notifier.notify(account, "Освободи се час при д-р " + doctor.fullName() + " на "
                        + event.startsAt().format(WHEN) + ". Запишете се в системата.");
            }
            entry.markNotified(now);
        }
    }
}
