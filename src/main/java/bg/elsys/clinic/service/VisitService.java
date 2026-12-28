package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AppointmentStatus;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Icd10Code;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.Icd10Repository;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Runs the examination itself. Only the doctor of the appointment may open, change or close its visit.
 */
@Service
public class VisitService {

    private final VisitRepository visits;
    private final Icd10Repository icd10;
    private final AppointmentService appointments;
    private final StaffService staff;
    private final AuditService audit;
    private final Clock clock;

    public VisitService(VisitRepository visits, Icd10Repository icd10, AppointmentService appointments,
                        StaffService staff, AuditService audit, Clock clock) {
        this.visits = visits;
        this.icd10 = icd10;
        this.appointments = appointments;
        this.staff = staff;
        this.audit = audit;
        this.clock = clock;
    }

    /** Starts the visit for an active appointment. A booked appointment becomes confirmed. */
    @Transactional
    public Visit start(Long appointmentId, String doctorUsername) {
        Appointment appointment = appointments.get(appointmentId);
        Staff doctor = staff.getByUsername(doctorUsername);
        requireDoctorOf(appointment, doctor);
        if (!appointment.getStatus().isActive()) {
            throw new DomainRuleViolation("Визита не може да започне за час, който е " + appointment.getStatus().label());
        }
        if (appointment.getStatus().canMoveTo(AppointmentStatus.CONFIRMED)) {
            appointment.confirm();
        }
        return visits.findByAppointment(appointment).orElseGet(() -> {
            Visit created = visits.save(new Visit(appointment));
            audit.record(AuditAction.CREATE, "Visit", created.getId(), appointment.getPatient().getId());
            return created;
        });
    }

    /** The visits that have been started for the given appointments, by appointment id. */
    @Transactional(readOnly = true)
    public Map<Long, Long> visitIdsByAppointment(List<Appointment> appointmentsOfDay) {
        Map<Long, Long> ids = new HashMap<>();
        for (Appointment appointment : appointmentsOfDay) {
            visits.findByAppointment(appointment).ifPresent(visit -> ids.put(appointment.getId(), visit.getId()));
        }
        return ids;
    }

    /** Opens a visit for reading. Every opening is logged. */
    @Transactional
    public Visit open(Long visitId, String doctorUsername) {
        Visit visit = ownedVisit(visitId, doctorUsername);
        audit.record(AuditAction.READ, "Visit", visitId, visit.getAppointment().getPatient().getId());
        return visit;
    }

    @Transactional
    public void updateExamination(Long visitId, String doctorUsername, String complaint, String diagnosisCode,
                                  String treatment, String recommendations) {
        Visit visit = ownedVisit(visitId, doctorUsername);
        Icd10Code diagnosis = diagnosisCode == null || diagnosisCode.isBlank() ? null
                : icd10.findById(diagnosisCode.trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new DomainRuleViolation("Непознат код по МКБ-10: " + diagnosisCode));
        visit.updateExamination(complaint, diagnosis, treatment, recommendations);
        audit.record(AuditAction.UPDATE, "Visit", visitId, visit.getAppointment().getPatient().getId());
    }

    /** Closes the visit: it is locked, and its appointment is marked as completed. */
    @Transactional
    public void close(Long visitId, String doctorUsername) {
        Visit visit = ownedVisit(visitId, doctorUsername);
        visit.close(LocalDateTime.now(clock));
        visit.getAppointment().complete();
        audit.record(AuditAction.UPDATE, "Visit", visitId, visit.getAppointment().getPatient().getId());
    }

    private Visit ownedVisit(Long visitId, String doctorUsername) {
        Visit visit = visits.findById(visitId)
                .orElseThrow(() -> new DomainRuleViolation("Визитата не е намерена"));
        requireDoctorOf(visit.getAppointment(), staff.getByUsername(doctorUsername));
        return visit;
    }

    private static void requireDoctorOf(Appointment appointment, Staff doctor) {
        if (!appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new AccessDeniedException("Този преглед е на друг лекар");
        }
    }
}
