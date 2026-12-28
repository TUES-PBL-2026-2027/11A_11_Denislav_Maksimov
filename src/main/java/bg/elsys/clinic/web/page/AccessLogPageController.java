package bg.elsys.clinic.web.page;

import bg.elsys.clinic.service.AuditService;
import bg.elsys.clinic.service.PatientService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Who has read or changed a patient's data, for the administrator. */
@Controller
@RequestMapping("/admin/access-log")
public class AccessLogPageController {

    private final PatientService patients;
    private final AuditService audit;
    private final PatientSearch search;

    AccessLogPageController(PatientService patients, AuditService audit, PatientSearch search) {
        this.patients = patients;
        this.audit = audit;
        this.search = search;
    }

    @GetMapping
    public String accessLog(@RequestParam(required = false) String patientId,
                            @RequestParam(required = false) String q, Model model) {
        model.addAttribute("search", true);
        search.fill(model, q);
        Long id = Inputs.optionalId(patientId);
        if (id != null) {
            model.addAttribute("patient", patients.getPatient(id));
            model.addAttribute("entries", audit.entriesForPatient(id));
        }
        return "access-log";
    }

    @PostMapping("/search")
    public String searchAccessLog(@RequestParam String q, RedirectAttributes redirect) {
        return search.search(q, "/admin/access-log", "/admin/access-log?patientId=", redirect);
    }
}
