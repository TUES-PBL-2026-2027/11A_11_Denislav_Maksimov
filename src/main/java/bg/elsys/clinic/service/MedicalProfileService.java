package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Allergy;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.ChronicCondition;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.repository.AllergyRepository;
import bg.elsys.clinic.repository.ChronicConditionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Keeps what every doctor must know about a patient: allergies, chronic conditions, blood type.
 */
@Service
public class MedicalProfileService {

    private final PatientService patients;
    private final AllergyRepository allergies;
    private final ChronicConditionRepository conditions;
    private final AuditService audit;
    private final Clock clock;

    public MedicalProfileService(PatientService patients, AllergyRepository allergies,
                                 ChronicConditionRepository conditions, AuditService audit, Clock clock) {
        this.patients = patients;
        this.allergies = allergies;
        this.conditions = conditions;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public void updateBloodType(Long patientId, String bloodType) {
        patients.getPatient(patientId).updateBloodType(bloodType);
        audit.record(AuditAction.UPDATE, "Patient", patientId, patientId);
    }

    @Transactional
    public Allergy addAllergy(Long patientId, String substance, Severity severity) {
        Patient patient = patients.getPatient(patientId);
        if (substance != null && allergiesOf(patient).stream()
                .anyMatch(known -> known.getSubstance().equalsIgnoreCase(substance.trim()))) {
            throw new DomainRuleViolation("Тази алергия вече е записана");
        }
        Allergy allergy = allergies.save(new Allergy(patient, substance, severity));
        audit.record(AuditAction.CREATE, "Allergy", allergy.getId(), patientId);
        return allergy;
    }

    @Transactional
    public ChronicCondition addChronicCondition(Long patientId, String name, Integer sinceYear) {
        Patient patient = patients.getPatient(patientId);
        if (name != null && conditionsOf(patient).stream()
                .anyMatch(known -> known.getName().equalsIgnoreCase(name.trim()))) {
            throw new DomainRuleViolation("Това заболяване вече е записано");
        }
        ChronicCondition condition = conditions.save(new ChronicCondition(patient, name, sinceYear,
                LocalDate.now(clock).getYear()));
        audit.record(AuditAction.CREATE, "ChronicCondition", condition.getId(), patientId);
        return condition;
    }

    /** Removes an allergy that was entered by mistake. The audit log keeps who removed it. */
    @Transactional
    public void removeAllergy(Long patientId, Long allergyId) {
        Allergy allergy = allergies.findById(allergyId)
                .filter(found -> found.getPatient().getId().equals(patientId))
                .orElseThrow(() -> new DomainRuleViolation("Алергията не е намерена"));
        allergies.delete(allergy);
        audit.record(AuditAction.DELETE, "Allergy", allergyId, patientId);
    }

    /** Removes a chronic condition that was entered by mistake. The audit log keeps who removed it. */
    @Transactional
    public void removeChronicCondition(Long patientId, Long conditionId) {
        ChronicCondition condition = conditions.findById(conditionId)
                .filter(found -> found.getPatient().getId().equals(patientId))
                .orElseThrow(() -> new DomainRuleViolation("Заболяването не е намерено"));
        conditions.delete(condition);
        audit.record(AuditAction.DELETE, "ChronicCondition", conditionId, patientId);
    }

    @Transactional(readOnly = true)
    public List<Allergy> allergiesOf(Patient patient) {
        return allergies.findByPatientOrderBySubstanceAsc(patient);
    }

    @Transactional(readOnly = true)
    public List<ChronicCondition> conditionsOf(Patient patient) {
        return conditions.findByPatientOrderByNameAsc(patient);
    }
}
