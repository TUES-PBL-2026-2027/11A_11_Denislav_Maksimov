package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AppointmentStatus;
import bg.elsys.clinic.domain.Attachment;
import bg.elsys.clinic.domain.DocumentDraft;
import bg.elsys.clinic.domain.DocumentType;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Prescription;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.AttachmentService;
import bg.elsys.clinic.service.AuditService;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.DocumentService;
import bg.elsys.clinic.service.LabService;
import bg.elsys.clinic.service.MedicalRecordService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.PrescriptionService;
import bg.elsys.clinic.service.StaffService;
import bg.elsys.clinic.service.VisitService;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The doctor's pages: today's appointments, the examination, prescriptions, documents and lab orders. */
@Controller
@RequestMapping("/doctor")
public class DoctorPageController {

    private final StaffService staff;
    private final AppointmentService appointments;
    private final VisitService visits;
    private final MedicalRecordService records;
    private final PatientService patients;
    private final PrescriptionService prescriptions;
    private final DocumentService documents;
    private final LabService labs;
    private final AttachmentService attachments;
    private final CatalogService catalog;
    private final PatientSearch search;
    private final MedicalProfileForms profile;
    private final AuditService audit;
    private final Clock clock;

    DoctorPageController(StaffService staff, AppointmentService appointments,
                                VisitService visits, MedicalRecordService records, PatientService patients,
                                PrescriptionService prescriptions, DocumentService documents, LabService labs,
                                AttachmentService attachments, CatalogService catalog, PatientSearch search,
                                MedicalProfileForms profile, AuditService audit, Clock clock) {
        this.staff = staff;
        this.appointments = appointments;
        this.visits = visits;
        this.records = records;
        this.patients = patients;
        this.prescriptions = prescriptions;
        this.documents = documents;
        this.labs = labs;
        this.attachments = attachments;
        this.catalog = catalog;
        this.search = search;
        this.profile = profile;
        this.audit = audit;
        this.clock = clock;
    }

    @GetMapping({"", "/"})
    public String day(Authentication auth, @RequestParam(required = false) String date, Model model) {
        Staff doctor = me(auth);
        LocalDate chosen = Inputs.optionalDate(date);
        LocalDate day = chosen != null ? chosen : LocalDate.now(clock);
        List<Appointment> ofDay = appointments.forDoctorOnDay(doctor, day);
        model.addAttribute("doctor", doctor);
        model.addAttribute("day", day);
        model.addAttribute("isToday", day.equals(LocalDate.now(clock)));
        model.addAttribute("appointments", ofDay);
        model.addAttribute("visitIds", visits.visitIdsByAppointment(ofDay));
        return "doctor/home";
    }

    /** The week, Monday to Sunday, that contains the chosen day. */
    @GetMapping("/week")
    public String week(Authentication auth, @RequestParam(required = false) String date, Model model) {
        Staff doctor = me(auth);
        LocalDate chosen = Inputs.optionalDate(date);
        LocalDate monday = (chosen != null ? chosen : LocalDate.now(clock))
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);
        Map<LocalDate, List<Appointment>> byDay = appointments.forDoctorBetween(doctor, monday, sunday).stream()
                .filter(appointment -> appointment.getStatus() != AppointmentStatus.CANCELLED)
                .collect(Collectors.groupingBy(appointment -> appointment.getStartsAt().toLocalDate()));
        model.addAttribute("doctor", doctor);
        model.addAttribute("monday", monday);
        model.addAttribute("sunday", sunday);
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("days", monday.datesUntil(sunday.plusDays(1)).toList());
        model.addAttribute("byDay", byDay);
        model.addAttribute("hours", staff.workingHoursOf(doctor.getId()).stream()
                .collect(Collectors.toMap(WorkingHours::getDayOfWeek, hours -> hours)));
        model.addAttribute("absences", staff.unavailabilityOf(doctor.getId()).stream()
                .filter(absence -> absence.overlaps(monday.atStartOfDay(), sunday.plusDays(1).atStartOfDay()))
                .toList());
        return "doctor/week";
    }

    @GetMapping("/patients")
    public String patients(@RequestParam(required = false) String q, Model model) {
        if (q != null && !q.isBlank()) {
            model.addAttribute("q", q.trim());
            model.addAttribute("results", patients.search(q.trim()));
        }
        return "doctor/patients";
    }

    @PostMapping("/search")
    public String search(@RequestParam String q, RedirectAttributes redirect) {
        return search.search(q, "/doctor/patients", "/doctor/patients/", redirect);
    }

    @PostMapping("/patients/{id}/allergies")
    public String addAllergy(@PathVariable Long id, @RequestParam String substance, @RequestParam Severity severity,
                             RedirectAttributes redirect) {
        profile.addAllergy(id, substance, severity, redirect);
        return "redirect:/doctor/patients/" + id;
    }

    @PostMapping("/patients/{id}/conditions")
    public String addCondition(@PathVariable Long id, @RequestParam String name,
                               @RequestParam(required = false) String sinceYear, RedirectAttributes redirect) {
        profile.addCondition(id, name, sinceYear, redirect);
        return "redirect:/doctor/patients/" + id;
    }

    @PostMapping("/patients/{id}/allergies/{allergyId}/remove")
    public String removeAllergy(@PathVariable Long id, @PathVariable Long allergyId, RedirectAttributes redirect) {
        profile.removeAllergy(id, allergyId, redirect);
        return "redirect:/doctor/patients/" + id;
    }

    @PostMapping("/patients/{id}/conditions/{conditionId}/remove")
    public String removeCondition(@PathVariable Long id, @PathVariable Long conditionId, RedirectAttributes redirect) {
        profile.removeCondition(id, conditionId, redirect);
        return "redirect:/doctor/patients/" + id;
    }

    @PostMapping("/patients/{id}/blood-type")
    public String bloodType(@PathVariable Long id, @RequestParam(required = false) String bloodType,
                            RedirectAttributes redirect) {
        profile.updateBloodType(id, bloodType, redirect);
        return "redirect:/doctor/patients/" + id;
    }

    @PostMapping("/appointments/{id}/start")
    public String start(Authentication auth, @PathVariable Long id) {
        Visit visit = visits.start(id, auth.getName());
        return "redirect:/doctor/visits/" + visit.getId();
    }

    @GetMapping("/visits/{id}")
    public String visit(Authentication auth, @PathVariable Long id, Model model) {
        Visit visit = visits.open(id, auth.getName());
        Patient patient = visit.getAppointment().getPatient();
        model.addAttribute("visit", visit);
        model.addAttribute("patient", patient);
        model.addAttribute("maskedEgn", patients.maskedEgn(patient));
        model.addAttribute("allergies", patients.allergiesOf(patient));
        model.addAttribute("conditions", patients.conditionsOf(patient));
        model.addAttribute("measurements", records.measurementsOf(patient));
        model.addAttribute("prescriptions", prescriptions.forVisit(visit));
        model.addAttribute("documents", documents.forVisit(visit));
        model.addAttribute("labOrders", labs.ordersOf(visit));
        model.addAttribute("attachments", attachments.forVisit(visit));
        model.addAttribute("changes", audit.changesOf("Visit", id));
        model.addAttribute("labTests", catalog.labTests());
        model.addAttribute("medicines", catalog.medicines());
        model.addAttribute("documentTypes", DocumentType.values());
        return "doctor/visit";
    }

    @PostMapping("/visits/{id}/examination")
    public String examination(Authentication auth, @PathVariable Long id, @RequestParam(required = false) String complaint,
                              @RequestParam(required = false) String diagnosisCode,
                              @RequestParam(required = false) String treatment,
                              @RequestParam(required = false) String recommendations,
                              RedirectAttributes redirect) {
        visits.updateExamination(id, auth.getName(), Inputs.optionalText(complaint),
                Inputs.optionalText(diagnosisCode), Inputs.optionalText(treatment),
                Inputs.optionalText(recommendations));
        redirect.addFlashAttribute("message", "Прегледът е запазен.");
        return "redirect:/doctor/visits/" + id;
    }

    @PostMapping("/visits/{id}/measurements")
    public String measure(Authentication auth, @PathVariable Long id, @RequestParam(required = false) String weightKg,
                          @RequestParam(required = false) String heightCm,
                          @RequestParam(required = false) String temperatureC,
                          @RequestParam(required = false) String pulse,
                          @RequestParam(required = false) String systolic,
                          @RequestParam(required = false) String diastolic, RedirectAttributes redirect) {
        Visit visit = visits.open(id, auth.getName());
        if (visit.isLocked()) {
            throw new DomainRuleViolation("Визитата е заключена и не може да се променя");
        }
        records.addMeasurement(visit.getAppointment().getPatient().getId(), id,
                Inputs.measurement(weightKg, heightCm, temperatureC, pulse, systolic, diastolic));
        redirect.addFlashAttribute("message", "Измерванията са записани.");
        return "redirect:/doctor/visits/" + id;
    }

    @PostMapping("/visits/{id}/close")
    public String close(Authentication auth, @PathVariable Long id, RedirectAttributes redirect) {
        visits.close(id, auth.getName());
        redirect.addFlashAttribute("message", "Визитата е приключена и заключена.");
        return "redirect:/doctor/visits/" + id;
    }

    /** Medicine rows come as parallel lists; a row with no medicine is skipped. */
    @PostMapping("/visits/{id}/prescriptions")
    public String prescribe(Authentication auth, @PathVariable Long id,
                            @RequestParam(value = "medicineId", required = false) List<String> medicineIds,
                            @RequestParam(value = "dose", required = false) List<String> doses,
                            @RequestParam(value = "timesPerDay", required = false) List<String> timesPerDay,
                            @RequestParam(value = "durationDays", required = false) List<String> durationDays,
                            RedirectAttributes redirect) {
        List<PrescriptionService.ItemRequest> items = new ArrayList<>();
        if (medicineIds != null) {
            for (int row = 0; row < medicineIds.size(); row++) {
                if (Inputs.text(medicineIds.get(row)).isEmpty()) {
                    continue;
                }
                items.add(new PrescriptionService.ItemRequest(
                        Inputs.requiredId(medicineIds.get(row), "лекарство"),
                        Inputs.text(at(doses, row)),
                        Inputs.requiredInt(at(timesPerDay, row), "брой приема на ден"),
                        Inputs.requiredInt(at(durationDays, row), "продължителност в дни")));
            }
        }
        PrescriptionService.Result result = prescriptions.issue(id, auth.getName(), items);
        redirect.addFlashAttribute("message", "Рецептата " + result.prescription().getNumber() + " е издадена.");
        redirect.addFlashAttribute("warnings", result.warnings());
        return "redirect:/doctor/visits/" + id;
    }

    @PostMapping("/visits/{id}/documents")
    public String document(Authentication auth, @PathVariable Long id, @RequestParam String type,
                           @RequestParam(required = false) String details,
                           @RequestParam(required = false) String validFrom,
                           @RequestParam(required = false) String validTo, RedirectAttributes redirect) {
        MedicalDocument issued = documents.issue(id, auth.getName(), DocumentType.valueOf(type),
                new DocumentDraft(Inputs.optionalText(details), Inputs.optionalDate(validFrom),
                        Inputs.optionalDate(validTo)));
        redirect.addFlashAttribute("message", "Документът " + issued.getNumber() + " е издаден.");
        return "redirect:/doctor/visits/" + id;
    }

    @PostMapping("/visits/{id}/lab-orders")
    public String order(Authentication auth, @PathVariable Long id, @RequestParam String testTypeId,
                        RedirectAttributes redirect) {
        visits.open(id, auth.getName());
        labs.order(id, Inputs.requiredId(testTypeId, "вид анализ"));
        redirect.addFlashAttribute("message", "Анализът е поръчан.");
        return "redirect:/doctor/visits/" + id;
    }

    @PostMapping("/visits/{id}/attachments")
    public String attach(Authentication auth, @PathVariable Long id, @RequestParam MultipartFile file,
                         RedirectAttributes redirect) throws IOException {
        visits.open(id, auth.getName());
        attachments.attach(id, file.getOriginalFilename(), file.getBytes());
        redirect.addFlashAttribute("message", "Файлът е качен.");
        return "redirect:/doctor/visits/" + id;
    }

    @GetMapping("/attachments/{id}")
    public ResponseEntity<Resource> attachment(Authentication auth, @PathVariable Long id) {
        Attachment attachment = attachments.attachment(id);
        ownVisit(attachment.getVisit().getAppointment().getDoctor(), auth.getName());
        return Downloads.file(attachments.file(id), attachment.getFileName(), attachment.getContentType());
    }

    @GetMapping("/documents/{id}/pdf")
    public ResponseEntity<byte[]> documentPdf(Authentication auth, @PathVariable Long id) {
        MedicalDocument document = documents.get(id);
        ownVisit(document.getVisit().getAppointment().getDoctor(), auth.getName());
        return Downloads.pdf(documents.pdf(id), document.getNumber());
    }

    @GetMapping("/prescriptions/{id}/pdf")
    public ResponseEntity<byte[]> prescriptionPdf(Authentication auth, @PathVariable Long id) {
        Prescription prescription = prescriptions.get(id);
        ownVisit(prescription.getVisit().getAppointment().getDoctor(), auth.getName());
        return Downloads.pdf(prescriptions.pdf(id), prescription.getNumber());
    }

    /** A patient's history for the doctor. Opening the file is logged for the patient. */
    @GetMapping("/patients/{id}")
    public String patient(Authentication auth, @PathVariable Long id, Model model) {
        Patient patient = patients.openFile(id);
        model.addAttribute("doctor", me(auth));
        model.addAttribute("patient", patient);
        model.addAttribute("maskedEgn", patients.maskedEgn(patient));
        profile.fill(model, patient, "/doctor/patients/" + id);
        model.addAttribute("measurements", records.measurementsOf(patient));
        List<Visit> history = records.historyOf(patient);
        model.addAttribute("visits", history);
        model.addAttribute("prescriptions", prescriptions.forPatient(patient));
        model.addAttribute("documents", history.stream()
                .flatMap(visit -> documents.forVisit(visit).stream()).toList());
        model.addAttribute("labResults", labs.resultsOf(patient));
        return "doctor/patient";
    }

    private Staff me(Authentication auth) {
        return staff.getByUsername(auth.getName());
    }

    private void ownVisit(Staff doctor, String username) {
        if (!doctor.getUserAccount().getUsername().equalsIgnoreCase(username)) {
            throw new AccessDeniedException("Този файл е от преглед на друг лекар");
        }
    }

    private static String at(List<String> values, int index) {
        return values == null || index >= values.size() ? "" : values.get(index);
    }
}
