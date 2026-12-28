package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Allergy;
import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.DrugInteraction;
import bg.elsys.clinic.domain.Medicine;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Prescription;
import bg.elsys.clinic.domain.PrescriptionItem;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.DocumentNumbers;
import bg.elsys.clinic.repository.DrugInteractionRepository;
import bg.elsys.clinic.repository.MedicineRepository;
import bg.elsys.clinic.repository.PrescriptionRepository;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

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

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final PrescriptionRepository prescriptions;
    private final MedicineRepository medicines;
    private final DrugInteractionRepository interactions;
    private final VisitRepository visits;
    private final DocumentNumbers numbers;
    private final PatientService patients;
    private final StaffService staff;
    private final DocumentRenderer renderer;
    private final AuditService audit;
    private final Clock clock;

    public PrescriptionService(PrescriptionRepository prescriptions, MedicineRepository medicines,
                               DrugInteractionRepository interactions, VisitRepository visits,
                               DocumentNumbers numbers, PatientService patients, StaffService staff,
                               DocumentRenderer renderer, AuditService audit, Clock clock) {
        this.prescriptions = prescriptions;
        this.medicines = medicines;
        this.interactions = interactions;
        this.visits = visits;
        this.numbers = numbers;
        this.patients = patients;
        this.staff = staff;
        this.renderer = renderer;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public Result issue(Long visitId, String doctorUsername, List<ItemRequest> items) {
        Visit visit = visits.findById(visitId)
                .orElseThrow(() -> new DomainRuleViolation("Визитата не е намерена"));
        if (!visit.getAppointment().getDoctor().getId().equals(staff.getByUsername(doctorUsername).getId())) {
            throw new DomainRuleViolation("Рецептата може да се издаде само от лекаря на визитата");
        }
        if (visit.isLocked()) {
            throw new DomainRuleViolation("Визитата е заключена; рецепта не може да се издаде");
        }
        if (items == null || items.isEmpty()) {
            throw new DomainRuleViolation("Добавете поне едно лекарство");
        }
        List<Medicine> chosen = new ArrayList<>();
        for (ItemRequest item : items) {
            chosen.add(medicines.findById(item.medicineId())
                    .orElseThrow(() -> new DomainRuleViolation("Лекарството не е намерено")));
        }
        List<String> warnings = new ArrayList<>();
        warnings.addAll(allergyWarnings(visit, chosen));
        warnings.addAll(interactionWarnings(visit, chosen));

        String number = numbers.next("RX", LocalDate.now(clock).getYear());
        Prescription prescription = new Prescription(visit, number, LocalDate.now(clock));
        for (int index = 0; index < items.size(); index++) {
            ItemRequest item = items.get(index);
            prescription.addItem(chosen.get(index), item.dose(), item.timesPerDay(), item.durationDays());
        }
        Prescription saved = prescriptions.save(prescription);
        audit.record(AuditAction.CREATE, "Prescription", saved.getId(), visit.getAppointment().getPatient().getId());
        return new Result(saved, List.copyOf(warnings));
    }

    private List<String> allergyWarnings(Visit visit, List<Medicine> chosen) {
        List<String> warnings = new ArrayList<>();
        List<Allergy> allergies = patientAllergies(visit);
        for (Medicine medicine : chosen) {
            for (Allergy allergy : allergies) {
                if (matches(allergy.getSubstance(), medicine.getActiveSubstance())
                        || matches(allergy.getSubstance(), medicine.getName())) {
                    warnings.add("Алергия към „" + allergy.getSubstance() + "“: препаратът „"
                            + medicine.getName() + "“ може да предизвика реакция (тежест: " + allergy.getSeverity().label() + ").");
                }
            }
        }
        return warnings;
    }

    /** Checks the new medicines against each other and against those the patient is still taking. */
    private List<String> interactionWarnings(Visit visit, List<Medicine> chosen) {
        LocalDate today = LocalDate.now(clock);
        Set<Long> chosenIds = chosen.stream().map(Medicine::getId).collect(Collectors.toSet());
        List<Medicine> all = new ArrayList<>(chosen);
        prescriptions.findByPatient(visit.getAppointment().getPatient()).stream()
                .flatMap(earlier -> earlier.getItems().stream())
                .filter(item -> item.isTakenOn(today))
                .map(PrescriptionItem::getMedicine)
                .forEach(all::add);
        List<String> warnings = new ArrayList<>();
        for (DrugInteraction interaction : interactions.findAmong(all)) {
            if (!chosenIds.contains(interaction.getMedicineA().getId())
                    && !chosenIds.contains(interaction.getMedicineB().getId())) {
                continue; // both were prescribed earlier, and the doctor was warned then
            }
            warnings.add("Взаимодействие между „" + interaction.getMedicineA().getName() + "“ и „"
                    + interaction.getMedicineB().getName() + "“: " + interaction.getWarning());
        }
        return warnings;
    }

    private List<Allergy> patientAllergies(Visit visit) {
        return patients.allergiesOf(visit.getAppointment().getPatient());
    }

    private static boolean matches(String allergySubstance, String medicineText) {
        String allergy = allergySubstance.toLowerCase(Locale.ROOT);
        String medicine = medicineText.toLowerCase(Locale.ROOT);
        return medicine.contains(allergy) || allergy.contains(medicine);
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

    @Transactional(readOnly = true)
    public Prescription get(Long prescriptionId) {
        return prescriptions.findById(prescriptionId)
                .orElseThrow(() -> new DomainRuleViolation("Рецептата не е намерена"));
    }

    /** The printed prescription. The caller must already have checked who may see it. */
    @Transactional
    public byte[] pdf(Long prescriptionId) {
        Prescription prescription = get(prescriptionId);
        Appointment appointment = prescription.getVisit().getAppointment();
        audit.record(AuditAction.READ, "Prescription", prescriptionId, appointment.getPatient().getId());
        List<String> lines = new ArrayList<>();
        lines.add("Номер: " + prescription.getNumber());
        lines.add("Издадена на: " + prescription.getIssuedOn().format(DATE));
        lines.add("Пациент: " + appointment.getPatient().fullName());
        lines.add("Лекар: д-р " + appointment.getDoctor().fullName());
        int position = 1;
        for (PrescriptionItem item : prescription.getItems()) {
            lines.add("");
            lines.add(position++ + ". " + item.getMedicine().getName()
                    + " (" + item.getMedicine().getActiveSubstance() + ")");
            lines.add("    " + item.getDose() + ", " + times(item.getTimesPerDay()) + " на ден, "
                    + days(item.getDurationDays()));
        }
        lines.add("");
        lines.add("");
        lines.add("Подпис на лекаря: ____________________");
        return renderer.render(new PrintedForm("Рецепта", lines));
    }

    private static String times(int count) {
        return count == 1 ? "1 път" : count + " пъти";
    }

    private static String days(int count) {
        return count == 1 ? "1 ден" : count + " дни";
    }
}
