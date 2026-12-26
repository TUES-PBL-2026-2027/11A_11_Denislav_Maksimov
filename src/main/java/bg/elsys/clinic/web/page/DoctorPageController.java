package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Attachment;
import bg.elsys.clinic.domain.DocumentDraft;
import bg.elsys.clinic.domain.DocumentType;
import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.AttachmentService;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
    private final Clock clock;

    public DoctorPageController(StaffService staff, AppointmentService appointments,
                                VisitService visits, MedicalRecordService records, PatientService patients,
                                PrescriptionService prescriptions, DocumentService documents, LabService labs,
                                AttachmentService attachments, CatalogService catalog, Clock clock) {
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
        this.clock = clock;
    }

    @GetMapping({"", "/"})
    public String today(Authentication auth, Model model) {
        Staff doctor = me(auth);
        LocalDate today = LocalDate.now(clock);
        model.addAttribute("doctor", doctor);
        model.addAttribute("today", today);
        model.addAttribute("appointments", appointments.forDoctorOnDay(doctor, today));
        return "doctor/home";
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

    /** A patient's history for the doctor. Opening the file is logged for the patient. */
    @GetMapping("/patients/{id}")
    public String patient(Authentication auth, @PathVariable Long id, Model model) {
        Patient patient = patients.openFile(id);
        model.addAttribute("doctor", me(auth));
        model.addAttribute("patient", patient);
        model.addAttribute("maskedEgn", patients.maskedEgn(patient));
        model.addAttribute("allergies", patients.allergiesOf(patient));
        model.addAttribute("conditions", patients.conditionsOf(patient));
        model.addAttribute("measurements", records.measurementsOf(patient));
        model.addAttribute("visits", records.historyOf(patient));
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
