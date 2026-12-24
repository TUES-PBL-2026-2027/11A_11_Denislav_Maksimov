package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Measurement;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.MeasurementRepository;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * The medical history of a patient: measurements and past visits.
 */
@Service
public class MedicalRecordService {

    /** The values a nurse or doctor measured. Each one may be left empty. */
    public record MeasurementValues(BigDecimal weightKg, Integer heightCm, BigDecimal temperatureC,
                                    Integer pulse, Integer systolic, Integer diastolic) {
    }

    private final MeasurementRepository measurements;
    private final VisitRepository visits;
    private final PatientService patients;
    private final AuditService audit;
    private final Clock clock;

    public MedicalRecordService(MeasurementRepository measurements, VisitRepository visits,
                                PatientService patients, AuditService audit, Clock clock) {
        this.measurements = measurements;
        this.visits = visits;
        this.patients = patients;
        this.audit = audit;
        this.clock = clock;
    }

    /** Records measurements for a patient, optionally linked to one of their visits. */
    @Transactional
    public Measurement addMeasurement(Long patientId, Long visitId, MeasurementValues values) {
        Patient patient = patients.getPatient(patientId);
        Visit visit = null;
        if (visitId != null) {
            visit = visits.findById(visitId)
                    .orElseThrow(() -> new DomainRuleViolation("Визитата не е намерена"));
            if (!visit.getAppointment().getPatient().getId().equals(patientId)) {
                throw new DomainRuleViolation("Визитата е на друг пациент");
            }
        }
        Measurement saved = measurements.save(new Measurement(patient, visit, LocalDateTime.now(clock),
                values.weightKg(), values.heightCm(), values.temperatureC(), values.pulse(),
                values.systolic(), values.diastolic()));
        audit.record(AuditAction.CREATE, "Measurement", saved.getId(), patientId);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Measurement> measurementsOf(Patient patient) {
        return measurements.findByPatientOrderByMeasuredAtDesc(patient);
    }

    /** The patient's visits, newest first. Reading the history is logged. */
    @Transactional
    public List<Visit> historyOf(Patient patient) {
        audit.record(AuditAction.READ, "VisitHistory", patient.getId(), patient.getId());
        return visits.findHistory(patient);
    }
}
