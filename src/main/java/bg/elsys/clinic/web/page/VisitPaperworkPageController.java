package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.DocumentDraft;
import bg.elsys.clinic.domain.DocumentType;
import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.service.AttachmentService;
import bg.elsys.clinic.service.DocumentService;
import bg.elsys.clinic.service.LabService;
import bg.elsys.clinic.service.PrescriptionService;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

/** What the doctor adds to a visit: prescriptions, documents, laboratory orders, files. */
@Controller
@RequestMapping("/doctor")
public class VisitPaperworkPageController {

    private final PrescriptionService prescriptions;
    private final DocumentService documents;
    private final LabService labs;
    private final AttachmentService attachments;

    VisitPaperworkPageController(PrescriptionService prescriptions, DocumentService documents, LabService labs,
                                 AttachmentService attachments) {
        this.prescriptions = prescriptions;
        this.documents = documents;
        this.labs = labs;
        this.attachments = attachments;
    }

    @PostMapping("/visits/{id}/prescriptions")
    public String prescribe(Authentication auth, @PathVariable Long id,
                            @RequestParam MultiValueMap<String, String> parameters, RedirectAttributes redirect) {
        PrescriptionService.Result result = prescriptions.issue(id, auth.getName(),
                PrescriptionForm.items(parameters));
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
        labs.order(id, auth.getName(), Inputs.requiredId(testTypeId, "вид анализ"));
        redirect.addFlashAttribute("message", "Анализът е поръчан.");
        return "redirect:/doctor/visits/" + id;
    }

    @PostMapping("/visits/{id}/attachments")
    public String attach(Authentication auth, @PathVariable Long id, @RequestParam MultipartFile file,
                         RedirectAttributes redirect) throws IOException {
        attachments.attach(id, auth.getName(), file.getOriginalFilename(), file.getBytes());
        redirect.addFlashAttribute("message", "Файлът е качен.");
        return "redirect:/doctor/visits/" + id;
    }

    @GetMapping("/attachments/{id}")
    public ResponseEntity<Resource> attachment(Authentication auth, @PathVariable Long id) {
        return Downloads.file(attachments.openForDoctor(id, auth.getName()));
    }

    @GetMapping("/documents/{id}/pdf")
    public ResponseEntity<byte[]> documentPdf(Authentication auth, @PathVariable Long id) {
        return Downloads.pdf(documents.pdfForDoctor(id, auth.getName()));
    }

    @GetMapping("/prescriptions/{id}/pdf")
    public ResponseEntity<byte[]> prescriptionPdf(Authentication auth, @PathVariable Long id) {
        return Downloads.pdf(prescriptions.pdfForDoctor(id, auth.getName()));
    }
}
