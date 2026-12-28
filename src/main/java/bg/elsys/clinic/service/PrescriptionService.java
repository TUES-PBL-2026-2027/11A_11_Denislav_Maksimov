package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Medicine;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Prescription;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.DocumentNumbers;
import bg.elsys.clinic.repository.MedicineRepository;
import bg.elsys.clinic.repository.PrescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Issues prescriptions. The doctor is warned about allergies and about known drug interactions,
 * but the prescription is still issued: the doctor decides.
 */
@Service
public class PrescriptionService {

    /** One medicine line as typed by the doctor. */
    public record ItemRequest(Long medicineId, String dose, int timesPerDay, int durationDays) {
    }

    /** The issued prescription and the warnings the doctor should read. */
    public record Result(Prescription prescription, List<String> warnings) {
    }

    private final PrescriptionRepository prescriptions;
    private final MedicineRepository medicines;
    private final DocumentNumbers numbers;
    private final PrescriptionWarnings warnings;
    private final VisitAccess access;
    private final PrescriptionPrinter printer;
    private final AuditService audit;
    private final Clock clock;

    public PrescriptionService(PrescriptionRepository prescriptions, MedicineRepository medicines,
                               DocumentNumbers numbers, PrescriptionWarnings warnings, VisitAccess access,
                               PrescriptionPrinter printer, AuditService audit, Clock clock) {
        this.prescriptions = prescriptions;
        this.medicines = medicines;
        this.numbers = numbers;
        this.warnings = warnings;
        this.access = access;
        this.printer = printer;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Result issue(Long visitId, String doctorUsername, List<ItemRequest> items) {
        Visit visit = access.openOfDoctor(visitId, doctorUsername);
        if (items == null || items.isEmpty()) {
            throw new DomainRuleViolation("Добавете поне едно лекарство");
        }
        LocalDate today = LocalDate.now(clock);
        Prescription prescription = new Prescription(visit, numbers.next("RX", today.getYear()), today);
        List<Medicine> chosen = new ArrayList<>();
        for (ItemRequest item : items) {
            Medicine medicine = medicines.findById(item.medicineId())
                    .orElseThrow(() -> new DomainRuleViolation("Лекарството не е намерено"));
            chosen.add(medicine);
            prescription.addItem(medicine, item.dose(), item.timesPerDay(), item.durationDays());
        }
        Patient patient = visit.getAppointment().getPatient();
        List<String> texts = warnings.about(chosen, patient); // before saving, so the new prescription is not "earlier"
        Prescription saved = prescriptions.save(prescription);
        audit.record(AuditAction.CREATE, "Prescription", saved.getId(), patient.getId());
        return new Result(saved, texts);
    }

    @Transactional(readOnly = true)
    public List<Prescription> forVisit(Visit visit) {
        return prescriptions.findByVisitOrderByIssuedOnAsc(visit);
    }

    /** All prescriptions of a patient, newest first. */
    @Transactional(readOnly = true)
    public List<Prescription> forPatient(Patient patient) {
        return prescriptions.findByPatient(patient);
    }

    private Prescription get(Long prescriptionId) {
        return prescriptions.findById(prescriptionId)
                .orElseThrow(() -> new DomainRuleViolation("Рецептата не е намерена"));
    }

    /** The PDF for the doctor who issued it. Printing is logged for the patient. */
    @Transactional
    public PrintedFile pdfForDoctor(Long prescriptionId, String doctorUsername) {
        Prescription prescription = get(prescriptionId);
        access.requireDoctor(prescription.getVisit().getAppointment(), doctorUsername);
        return print(prescription);
    }

    /** The PDF for the patient it was issued to. */
    @Transactional
    public PrintedFile pdfForPatient(Long prescriptionId, Long patientId) {
        Prescription prescription = get(prescriptionId);
        access.requirePatient(prescription.getVisit().getAppointment(), patientId);
        return print(prescription);
    }

    private PrintedFile print(Prescription prescription) {
        audit.record(AuditAction.READ, "Prescription", prescription.getId(),
                prescription.getVisit().getAppointment().getPatient().getId());
        return printer.print(prescription);
    }
}
