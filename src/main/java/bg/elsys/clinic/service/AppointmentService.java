package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DateFormats;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.ServiceItem;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.MedicalServiceRepository;
import bg.elsys.clinic.repository.PatientRepository;
import bg.elsys.clinic.repository.ServicePackageRepository;
import bg.elsys.clinic.repository.StaffRepository;
import bg.elsys.clinic.repository.VisitRepository;
import bg.elsys.clinic.service.event.AppointmentCancelled;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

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

    private final AppointmentRepository appointments;
    private final PatientRepository patients;
    private final StaffRepository staff;
    private final MedicalServiceRepository services;
    private final ServicePackageRepository packages;
    private final VisitRepository visits;
    private final ScheduleService schedule;
    private final AuditService audit;
    private final Notifier notifier;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointments, PatientRepository patients,
                              StaffRepository staff, MedicalServiceRepository services,
                              ServicePackageRepository packages, VisitRepository visits,
                              ScheduleService schedule, AuditService audit, Notifier notifier,
                              ApplicationEventPublisher events, Clock clock) {
        this.appointments = appointments;
        this.patients = patients;
        this.staff = staff;
        this.services = services;
        this.packages = packages;
        this.visits = visits;
        this.schedule = schedule;
        this.audit = audit;
        this.notifier = notifier;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Appointment book(Long patientId, Long doctorId, Long serviceId, LocalDateTime start) {
        return book(patientId, doctorId, services.findById(serviceId)
                .orElseThrow(() -> new DomainRuleViolation("Услугата не е намерена")), start);
    }

    /** Books every service of a package one after the other, as a single appointment. */
    @Transactional
    public Appointment bookPackage(Long patientId, Long doctorId, Long packageId, LocalDateTime start) {
        return book(patientId, doctorId, packages.findById(packageId)
                .orElseThrow(() -> new DomainRuleViolation("Пакетът не е намерен")), start);
    }

    private Appointment book(Long patientId, Long doctorId, ServiceItem item, LocalDateTime start) {
        Patient patient = patients.findById(patientId)
                .orElseThrow(() -> new DomainRuleViolation("Пациентът не е намерен"));
        Staff doctor = lockDoctor(doctorId);
        requireBookable(doctor, item, start, AppointmentRepository.NO_APPOINTMENT);
        item.priceOn(start.toLocalDate()); // refuses a service that has no price yet, or the visit could not be billed

        Appointment saved = saveOrReportConflict(Appointment.book(patient, doctor, item, start));
        audit.record(AuditAction.CREATE, "Appointment", saved.getId(), patientId);
        notifier.notify(patient.getUserAccount(),
                "Записахте час при " + doctor.fullName() + " на " + start.format(DateFormats.DATE_TIME) + ".");
        return saved;
    }

    /** Cancels an appointment for the reception desk, which may cancel any of them. */
    @Transactional
    public void cancel(Long appointmentId) {
        cancel(get(appointmentId));
    }

    /** Cancels an appointment for a patient, who may cancel only their own. */
    @Transactional
    public void cancelOwn(Long appointmentId, Long patientId) {
        cancel(getOwn(appointmentId, patientId));
    }

    private void cancel(Appointment appointment) {
        requireNotStarted(appointment);
        appointment.cancel();
        events.publishEvent(new AppointmentCancelled(appointment.getDoctor().getId(), appointment.getStartsAt()));
        notifier.notify(appointment.getPatient().getUserAccount(),
                "Часът ви на " + appointment.getStartsAt().format(DateFormats.DATE_TIME) + " е отменен.");
        audit.record(AuditAction.UPDATE, "Appointment", appointment.getId(), appointment.getPatient().getId());
    }

    /** Moves an appointment for the reception desk to another time with the same doctor. */
    @Transactional
    public void reschedule(Long appointmentId, LocalDateTime newStart) {
        reschedule(get(appointmentId), newStart);
    }

    /** Moves an appointment for a patient, who may move only their own. */
    @Transactional
    public void rescheduleOwn(Long appointmentId, Long patientId, LocalDateTime newStart) {
        reschedule(getOwn(appointmentId, patientId), newStart);
    }

    /** The old time is offered to the waiting list. */
    private void reschedule(Appointment appointment, LocalDateTime newStart) {
        requireNotStarted(appointment);
        LocalDateTime oldStart = appointment.getStartsAt();
        if (newStart.equals(oldStart)) {
            throw new DomainRuleViolation("Часът вече е записан за това време");
        }
        Staff doctor = lockDoctor(appointment.getDoctor().getId());
        requireBookable(doctor, appointment.getService(), newStart, appointment.getId());
        appointment.reschedule(newStart);
        saveOrReportConflict(appointment);
        events.publishEvent(new AppointmentCancelled(doctor.getId(), oldStart));
        notifier.notify(appointment.getPatient().getUserAccount(),
                "Часът ви е пренасрочен за " + newStart.format(DateFormats.DATE_TIME) + ".");
        audit.record(AuditAction.UPDATE, "Appointment", appointment.getId(), appointment.getPatient().getId());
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
        if (appointment.getStartsAt().isAfter(LocalDateTime.now(clock))) {
            throw new DomainRuleViolation("Неявяване се отбелязва след началото на часа. Преди това часът се отменя.");
        }
        if (visits.findByAppointment(appointment).isPresent()) {
            throw new DomainRuleViolation("Прегледът по този час вече е започнал");
        }
        appointment.markNoShow();
        audit.record(AuditAction.UPDATE, "Appointment", appointmentId, appointment.getPatient().getId());
    }

    /** The appointment, if it belongs to this patient. */
    @Transactional(readOnly = true)
    public Appointment getOwn(Long appointmentId, Long patientId) {
        Appointment appointment = get(appointmentId);
        if (!appointment.getPatient().getId().equals(patientId)) {
            throw new AccessDeniedException("Този час не е ваш");
        }
        return appointment;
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
        return forDoctorBetween(doctor, day, day);
    }

    /** The doctor's appointments from the first to the last day, both included. */
    @Transactional(readOnly = true)
    public List<Appointment> forDoctorBetween(Staff doctor, LocalDate first, LocalDate last) {
        return appointments.findOfDoctorBetween(doctor, first.atStartOfDay(), last.plusDays(1).atStartOfDay());
    }

    /** Everyone's appointments on one day, doctor by doctor. */
    @Transactional(readOnly = true)
    public List<Appointment> ofAllDoctorsOn(LocalDate day) {
        return staff.findActiveByRole(Role.DOCTOR).stream()
                .flatMap(doctor -> forDoctorOnDay(doctor, day).stream())
                .toList();
    }

    /** A past appointment, or one whose examination has begun, can no longer be moved or cancelled. */
    private void requireNotStarted(Appointment appointment) {
        if (!appointment.getStartsAt().isAfter(LocalDateTime.now(clock))) {
            throw new DomainRuleViolation("Часът вече е минал и не може да се променя");
        }
        if (visits.findByAppointment(appointment).isPresent()) {
            throw new DomainRuleViolation("Прегледът по този час вече е започнал");
        }
    }

    private Staff lockDoctor(Long doctorId) {
        return staff.lockById(doctorId)
                .orElseThrow(() -> new DomainRuleViolation("Лекарят не е намерен"));
    }

    private void requireBookable(Staff doctor, ServiceItem service, LocalDateTime start, long excludedId) {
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

    private String suggestionsText(Staff doctor, ServiceItem service, LocalDateTime wanted) {
        List<LocalDateTime> nearest = schedule.nearestFreeSlots(doctor, service, wanted, SUGGESTION_COUNT);
        if (nearest.isEmpty()) {
            return " Няма свободни часове през следващите дни.";
        }
        return " Най-близките свободни часове: "
                + nearest.stream().map(slot -> slot.format(DateFormats.DATE_TIME)).collect(Collectors.joining(", "));
    }

    private Appointment saveOrReportConflict(Appointment appointment) {
        try {
            return appointments.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException conflict) {
            throw new DomainRuleViolation("Часът вече е зает. Опитайте с друг час.");
        }
    }
}
