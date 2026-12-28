package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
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
    private final VisitAccess access;
    private final AuditService audit;
    private final Clock clock;

    public MedicalRecordService(MeasurementRepository measurements, VisitRepository visits,
                                PatientService patients, VisitAccess access, AuditService audit, Clock clock) {
        this.measurements = measurements;
        this.visits = visits;
        this.patients = patients;
        this.access = access;
        this.audit = audit;
        this.clock = clock;
    }

    /** Records measurements outside a visit, for example when the nurse sees the patient first. */
    @Transactional
    public Measurement addMeasurement(Long patientId, MeasurementValues values) {
        return save(patients.getPatient(patientId), null, values);
    }

    /** Records measurements during a visit that is not closed yet. */
    @Transactional
    public Measurement addMeasurementInVisit(Long visitId, String doctorUsername, MeasurementValues values) {
        Visit visit = access.openOfDoctor(visitId, doctorUsername);
        return save(visit.getAppointment().getPatient(), visit, values);
    }

    private Measurement save(Patient patient, Visit visit, MeasurementValues values) {
        Measurement saved = measurements.save(new Measurement(patient, visit, LocalDateTime.now(clock),
                values.weightKg(), values.heightCm(), values.temperatureC(), values.pulse(),
                values.systolic(), values.diastolic()));
        audit.record(AuditAction.CREATE, "Measurement", saved.getId(), patient.getId());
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
