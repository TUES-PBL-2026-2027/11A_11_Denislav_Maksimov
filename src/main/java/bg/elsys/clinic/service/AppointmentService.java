package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.MedicalService;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.MedicalServiceRepository;
import bg.elsys.clinic.repository.PatientRepository;
import bg.elsys.clinic.repository.StaffRepository;
import bg.elsys.clinic.service.event.AppointmentCancelled;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Books, moves and cancels appointments.
 *
 * <p>Two bookings for the same doctor cannot happen at the same time. The doctor's row is locked
 * first, so the second booking waits and then sees the first one. The unique index in the
 * database is the last safety net.
 */
@Service
public class AppointmentService {

    static final int SUGGESTION_COUNT = 3;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final AppointmentRepository appointments;
    private final PatientRepository patients;
    private final StaffRepository staff;
    private final MedicalServiceRepository services;
    private final ScheduleService schedule;
    private final AuditService audit;
    private final Notifier notifier;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointments, PatientRepository patients,
                              StaffRepository staff, MedicalServiceRepository services,
                              ScheduleService schedule, AuditService audit, Notifier notifier,
                              ApplicationEventPublisher events, Clock clock) {
        this.appointments = appointments;
        this.patients = patients;
        this.staff = staff;
        this.services = services;
        this.schedule = schedule;
        this.audit = audit;
        this.notifier = notifier;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Appointment book(Long patientId, Long doctorId, Long serviceId, LocalDateTime start) {
        Patient patient = patients.findById(patientId)
                .orElseThrow(() -> new DomainRuleViolation("Пациентът не е намерен"));
        Staff doctor = lockDoctor(doctorId);
        MedicalService service = services.findById(serviceId)
                .orElseThrow(() -> new DomainRuleViolation("Услугата не е намерена"));
        requireBookable(doctor, service, start, 0L);

        Appointment saved = saveOrReportConflict(Appointment.book(patient, doctor, service, start));
        audit.record(AuditAction.CREATE, "Appointment", saved.getId(), patientId);
        notifier.notify(patient.getUserAccount(),
                "Записахте час при " + doctor.fullName() + " на " + start.format(WHEN) + ".");
        return saved;
    }

    /**
     * Cancels an appointment. When {@code patientId} is given, only that patient's own appointment may be cancelled.
     */
    @Transactional
    public void cancel(Long appointmentId, Long patientId) {
        Appointment appointment = ownedAppointment(appointmentId, patientId);
        appointment.cancel();
        events.publishEvent(new AppointmentCancelled(appointment.getDoctor().getId(), appointment.getStartsAt()));
        notifier.notify(appointment.getPatient().getUserAccount(),
                "Часът ви на " + appointment.getStartsAt().format(WHEN) + " е отменен.");
        audit.record(AuditAction.UPDATE, "Appointment", appointmentId, appointment.getPatient().getId());
    }

    /** Moves an appointment to another time with the same doctor. */
    @Transactional
    public void reschedule(Long appointmentId, LocalDateTime newStart, Long patientId) {
        Appointment appointment = ownedAppointment(appointmentId, patientId);
        Staff doctor = lockDoctor(appointment.getDoctor().getId());
        requireBookable(doctor, appointment.getService(), newStart, appointmentId);
        appointment.reschedule(newStart);
        saveOrReportConflict(appointment);
        notifier.notify(appointment.getPatient().getUserAccount(),
                "Часът ви е пренасрочен за " + newStart.format(WHEN) + ".");
        audit.record(AuditAction.UPDATE, "Appointment", appointmentId, appointment.getPatient().getId());
    }

    @Transactional
    public void confirm(Long appointmentId) {
        Appointment appointment = get(appointmentId);
        appointment.confirm();
        audit.record(AuditAction.UPDATE, "Appointment", appointmentId, appointment.getPatient().getId());
    }

    @Transactional
    public void markNoShow(Long appointmentId) {
        Appointment appointment = get(appointmentId);
        appointment.markNoShow();
        audit.record(AuditAction.UPDATE, "Appointment", appointmentId, appointment.getPatient().getId());
    }

    @Transactional(readOnly = true)
    public Appointment get(Long appointmentId) {
        return appointments.findById(appointmentId)
                .orElseThrow(() -> new DomainRuleViolation("Часът не е намерен"));
    }

    @Transactional(readOnly = true)
    public List<Appointment> forPatient(Patient patient) {
        return appointments.findByPatientOrderByStartsAtDesc(patient);
    }

    @Transactional(readOnly = true)
    public List<Appointment> forDoctorOnDay(Staff doctor, LocalDate day) {
        return appointments.findByDoctorAndStartsAtBetweenOrderByStartsAtAsc(doctor,
                day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    private Appointment ownedAppointment(Long appointmentId, Long patientId) {
        Appointment appointment = get(appointmentId);
        if (patientId != null && !appointment.getPatient().getId().equals(patientId)) {
            throw new AccessDeniedException("Този час не е ваш");
        }
        return appointment;
    }

    private Staff lockDoctor(Long doctorId) {
        return staff.lockById(doctorId)
                .orElseThrow(() -> new DomainRuleViolation("Лекарят не е намерен"));
    }

    private void requireBookable(Staff doctor, MedicalService service, LocalDateTime start, long excludedId) {
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new DomainRuleViolation("Часът трябва да е в бъдещето");
        }
        LocalDateTime end = start.plusMinutes(service.durationMinutes());
        if (!schedule.withinWorkingHours(doctor, start, end)) {
            throw new DomainRuleViolation("Лекарят не работи в този час." + suggestionsText(doctor, service, start));
        }
        if (!schedule.isFree(doctor, start, end, excludedId)) {
            throw new DomainRuleViolation("Часът е зает." + suggestionsText(doctor, service, start));
        }
    }

    private String suggestionsText(Staff doctor, MedicalService service, LocalDateTime wanted) {
        List<LocalDateTime> nearest = schedule.nearestFreeSlots(doctor, service, wanted, SUGGESTION_COUNT);
        if (nearest.isEmpty()) {
            return " Няма свободни часове през следващите дни.";
        }
        return " Най-близките свободни часове: "
                + nearest.stream().map(slot -> slot.format(WHEN)).reduce((a, b) -> a + ", " + b).orElse("");
    }

    private Appointment saveOrReportConflict(Appointment appointment) {
        try {
            return appointments.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException conflict) {
            throw new DomainRuleViolation("Часът вече е зает. Опитайте с друг час.");
        }
    }
}
