package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.service.LabService;
import bg.elsys.clinic.service.MedicalRecordService;
import bg.elsys.clinic.service.PatientService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The nurse's pages: measurements for a patient and the laboratory work list. */
@Controller
@RequestMapping("/nurse")
public class NursePageController {

    private final PatientService patients;
    private final MedicalRecordService records;
    private final LabService labs;
    private final PatientSearch search;
    private final MedicalProfileForms profile;

    NursePageController(PatientService patients, MedicalRecordService records, LabService labs,
                        PatientSearch search, MedicalProfileForms profile) {
        this.patients = patients;
        this.records = records;
        this.labs = labs;
        this.search = search;
        this.profile = profile;
    }

    @GetMapping({"", "/"})
    public String home(@RequestParam(required = false) String q, Model model) {
        if (q != null && !q.isBlank()) {
            model.addAttribute("q", q.trim());
            model.addAttribute("results", patients.search(q.trim()));
        }
        model.addAttribute("pending", labs.pendingOrders());
        return "nurse/home";
    }

    @GetMapping("/patients/{id}")
    public String patient(@PathVariable Long id, Model model) {
        Patient patient = patients.openFile(id);
        model.addAttribute("patient", patient);
        model.addAttribute("maskedEgn", patients.maskedEgn(patient));
        profile.fill(model, patient, "/nurse/patients/" + id);
        model.addAttribute("measurements", records.measurementsOf(patient));
        return "nurse/patient";
    }

    @PostMapping("/search")
    public String search(@RequestParam String q, RedirectAttributes redirect) {
        return search.search(q, "/nurse", "/nurse/patients/", redirect);
    }

    @PostMapping("/patients/{id}/allergies")
    public String addAllergy(@PathVariable Long id, @RequestParam String substance, @RequestParam Severity severity,
                             RedirectAttributes redirect) {
        profile.addAllergy(id, substance, severity, redirect);
        return "redirect:/nurse/patients/" + id;
    }

    @PostMapping("/patients/{id}/conditions")
    public String addCondition(@PathVariable Long id, @RequestParam String name,
                               @RequestParam(required = false) String sinceYear, RedirectAttributes redirect) {
        profile.addCondition(id, name, sinceYear, redirect);
        return "redirect:/nurse/patients/" + id;
    }

    @PostMapping("/patients/{id}/allergies/{allergyId}/remove")
    public String removeAllergy(@PathVariable Long id, @PathVariable Long allergyId, RedirectAttributes redirect) {
        profile.removeAllergy(id, allergyId, redirect);
        return "redirect:/nurse/patients/" + id;
    }

    @PostMapping("/patients/{id}/conditions/{conditionId}/remove")
    public String removeCondition(@PathVariable Long id, @PathVariable Long conditionId, RedirectAttributes redirect) {
        profile.removeCondition(id, conditionId, redirect);
        return "redirect:/nurse/patients/" + id;
    }

    @PostMapping("/patients/{id}/blood-type")
    public String bloodType(@PathVariable Long id, @RequestParam(required = false) String bloodType,
                            RedirectAttributes redirect) {
        profile.updateBloodType(id, bloodType, redirect);
        return "redirect:/nurse/patients/" + id;
    }

    @PostMapping("/patients/{id}/measurements")
    public String measure(@PathVariable Long id, @RequestParam(required = false) String weightKg,
                          @RequestParam(required = false) String heightCm,
                          @RequestParam(required = false) String temperatureC,
                          @RequestParam(required = false) String pulse,
                          @RequestParam(required = false) String systolic,
                          @RequestParam(required = false) String diastolic, RedirectAttributes redirect) {
        records.addMeasurement(id, null,
                Inputs.measurement(weightKg, heightCm, temperatureC, pulse, systolic, diastolic));
        redirect.addFlashAttribute("message", "Измерванията са записани.");
        return "redirect:/nurse/patients/" + id;
    }

    @PostMapping("/lab/{orderId}/start")
    public String start(@PathVariable Long orderId, RedirectAttributes redirect) {
        labs.startTesting(orderId);
        redirect.addFlashAttribute("message", "Анализът е в процес.");
        return "redirect:/nurse";
    }

    @PostMapping("/lab/{orderId}/result")
    public String result(@PathVariable Long orderId, @RequestParam String value, RedirectAttributes redirect) {
        var entered = labs.enterResult(orderId, Inputs.requiredDecimal(value, "стойност"));
        redirect.addFlashAttribute("message", entered.isOutOfRange()
                ? "Резултатът е записан и е извън референтния интервал."
                : "Резултатът е записан.");
        return "redirect:/nurse";
    }
}
