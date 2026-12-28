package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Allergy;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.ChronicCondition;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Egn;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.UserAccount;
import bg.elsys.clinic.repository.AllergyRepository;
import bg.elsys.clinic.repository.ChronicConditionRepository;
import bg.elsys.clinic.repository.PatientRepository;
import bg.elsys.clinic.repository.StaffRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Registers patients and keeps their personal and medical profile up to date.
 */
@Service
public class PatientService {

    /** The data needed to open a patient file and its sign-in account. */
    public record Registration(String egn, String firstName, String lastName, String phone,
                               InsuranceStatus insuranceStatus, String username, String password) {
    }

    private final PatientRepository patients;
    private final StaffRepository staff;
    private final AllergyRepository allergies;
    private final ChronicConditionRepository conditions;
    private final AccountService accounts;
    private final PersonalNumberVault vault;
    private final AuditService audit;
    private final Clock clock;

    public PatientService(PatientRepository patients, StaffRepository staff, AllergyRepository allergies,
                          ChronicConditionRepository conditions, AccountService accounts,
                          PersonalNumberVault vault, AuditService audit, Clock clock) {
        this.patients = patients;
        this.staff = staff;
        this.allergies = allergies;
        this.conditions = conditions;
        this.accounts = accounts;
        this.vault = vault;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Patient register(Registration data) {
        Egn egn = Egn.parse(data.egn());
        if (egn.birthDate().isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("Датата на раждане в ЕГН е в бъдещето");
        }
        String searchKey = vault.searchKey(egn);
        if (patients.findByEgnHmac(searchKey).isPresent()) {
            throw new DomainRuleViolation("Пациент с този ЕГН вече е регистриран");
        }
        UserAccount account = accounts.createAccount(data.username(), data.password(), Role.PATIENT);
        Patient patient = new Patient(vault.encrypt(egn), searchKey, data.firstName(), data.lastName(),
                data.phone(), data.insuranceStatus());
        patient.linkAccount(account);
        Patient saved = patients.save(patient);
        audit.record(AuditAction.CREATE, "Patient", saved.getId(), saved.getId());
        return saved;
    }

    /** Looks a patient up by ЕГН. The lookup is logged, as reading the file is a sensitive action. */
    @Transactional
    public Optional<Patient> findByEgn(String rawEgn) {
        Egn egn = Egn.parse(rawEgn);
        Optional<Patient> found = patients.findByEgnHmac(vault.searchKey(egn));
        found.ifPresent(patient -> audit.record(AuditAction.READ, "Patient", patient.getId(), patient.getId()));
        return found;
    }

    /** Searches by name or phone. Search results do not count as reading the file, so they are not logged. */
    @Transactional(readOnly = true)
    public List<Patient> search(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return patients.searchByNameOrPhone(text.trim());
    }

    /** Opens the patient's file. Every opening is logged. */
    @Transactional
    public Patient openFile(Long patientId) {
        Patient patient = getPatient(patientId);
        audit.record(AuditAction.READ, "Patient", patient.getId(), patient.getId());
        return patient;
    }

    @Transactional(readOnly = true)
    public Patient getPatient(Long patientId) {
        return patients.findById(patientId)
                .orElseThrow(() -> new DomainRuleViolation("Пациентът не е намерен"));
    }

    @Transactional(readOnly = true)
    public Patient getByUsername(String username) {
        return accounts.findByUsername(username)
                .flatMap(patients::findByUserAccount)
                .orElseThrow(() -> new DomainRuleViolation("Към този акаунт няма пациентски картон"));
    }

    @Transactional
    public void updateContact(Long patientId, String phone, String email, String address, String emergencyContact) {
        Patient patient = getPatient(patientId);
        patient.updateContact(phone, email, address, emergencyContact);
        audit.record(AuditAction.UPDATE, "Patient", patientId, patientId);
    }

    @Transactional
    public void updateBloodType(Long patientId, String bloodType) {
        getPatient(patientId).updateBloodType(bloodType);
        audit.record(AuditAction.UPDATE, "Patient", patientId, patientId);
    }

    /** Changes the insurance and the personal doctor. No doctor id means no personal doctor. */
    @Transactional
    public void updateInsuranceAndDoctor(Long patientId, InsuranceStatus insuranceStatus, Long doctorId) {
        Patient patient = getPatient(patientId);
        Staff doctor = null;
        if (doctorId != null) {
            doctor = staff.findById(doctorId)
                    .orElseThrow(() -> new DomainRuleViolation("Лекарят не е намерен"));
            if (doctor.getRole() != Role.DOCTOR) {
                throw new DomainRuleViolation("Личният лекар трябва да е лекар");
            }
        }
        patient.updateInsurance(insuranceStatus);
        patient.assignPersonalDoctor(doctor);
        audit.record(AuditAction.UPDATE, "Patient", patientId, patientId);
    }

    @Transactional
    public Allergy addAllergy(Long patientId, String substance, Severity severity) {
        Patient patient = getPatient(patientId);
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
        Patient patient = getPatient(patientId);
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

    /** The ЕГН as it is shown on screen: only the last four digits. */
    @Transactional(readOnly = true)
    public String maskedEgn(Patient patient) {
        return vault.decrypt(patient.getEgnEncrypted()).masked();
    }
}
