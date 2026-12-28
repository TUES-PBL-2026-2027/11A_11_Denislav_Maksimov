package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.DocumentType;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.service.AttachmentService;
import bg.elsys.clinic.service.AuditService;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.DocumentService;
import bg.elsys.clinic.service.LabService;
import bg.elsys.clinic.service.MedicalProfileService;
import bg.elsys.clinic.service.MedicalRecordService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.PrescriptionService;
import bg.elsys.clinic.service.VisitService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The examination: from the start of a visit until it is closed. */
@Controller
@RequestMapping("/doctor")
public class VisitPageController {

    private final VisitService visits;
    private final MedicalRecordService records;
    private final PatientService patients;
    private final MedicalProfileService profiles;
    private final PrescriptionService prescriptions;
    private final DocumentService documents;
    private final LabService labs;
    private final AttachmentService attachments;
    private final CatalogService catalog;
    private final AuditService audit;

    VisitPageController(VisitService visits, MedicalRecordService records, PatientService patients,
                        MedicalProfileService profiles, PrescriptionService prescriptions,
                        DocumentService documents, LabService labs, AttachmentService attachments,
                        CatalogService catalog, AuditService audit) {
        this.visits = visits;
        this.records = records;
        this.patients = patients;
        this.profiles = profiles;
        this.prescriptions = prescriptions;
        this.documents = documents;
        this.labs = labs;
        this.attachments = attachments;
        this.catalog = catalog;
        this.audit = audit;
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
        model.addAttribute("allergies", profiles.allergiesOf(patient));
        model.addAttribute("conditions", profiles.conditionsOf(patient));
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
    public String examination(Authentication auth, @PathVariable Long id,
                              @RequestParam(required = false) String complaint,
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
    public String measure(Authentication auth, @PathVariable Long id, MeasurementForm form,
                          RedirectAttributes redirect) {
        records.addMeasurementInVisit(id, auth.getName(), form.values());
        redirect.addFlashAttribute("message", "Измерванията са записани.");
        return "redirect:/doctor/visits/" + id;
    }

    @PostMapping("/visits/{id}/close")
    public String close(Authentication auth, @PathVariable Long id, RedirectAttributes redirect) {
        visits.close(id, auth.getName());
        redirect.addFlashAttribute("message", "Визитата е приключена и заключена.");
        return "redirect:/doctor/visits/" + id;
    }
}
