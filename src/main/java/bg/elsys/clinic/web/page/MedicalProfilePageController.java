package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.service.MedicalProfileService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Changes a patient's allergies, chronic conditions or blood type. The nurse and the doctor have the same forms,
 * each under the address of their own area, and return to their own page.
 */
@Controller
@RequestMapping("/{area:nurse|doctor}/patients/{id}")
public class MedicalProfilePageController {

    private final MedicalProfileService profiles;

    MedicalProfilePageController(MedicalProfileService profiles) {
        this.profiles = profiles;
    }

    @PostMapping("/allergies")
    public String addAllergy(@PathVariable String area, @PathVariable Long id, @RequestParam String substance,
                             @RequestParam Severity severity, RedirectAttributes redirect) {
        profiles.addAllergy(id, substance, severity);
        return backToPatient(area, id, "Алергията е записана.", redirect);
    }

    @PostMapping("/allergies/{allergyId}/remove")
    public String removeAllergy(@PathVariable String area, @PathVariable Long id, @PathVariable Long allergyId,
                                RedirectAttributes redirect) {
        profiles.removeAllergy(id, allergyId);
        return backToPatient(area, id, "Алергията е премахната.", redirect);
    }

    @PostMapping("/conditions")
    public String addCondition(@PathVariable String area, @PathVariable Long id, @RequestParam String name,
                               @RequestParam(required = false) String sinceYear, RedirectAttributes redirect) {
        profiles.addChronicCondition(id, name, Inputs.optionalInt(sinceYear));
        return backToPatient(area, id, "Заболяването е записано.", redirect);
    }

    @PostMapping("/conditions/{conditionId}/remove")
    public String removeCondition(@PathVariable String area, @PathVariable Long id, @PathVariable Long conditionId,
                                  RedirectAttributes redirect) {
        profiles.removeChronicCondition(id, conditionId);
        return backToPatient(area, id, "Заболяването е премахнато.", redirect);
    }

    @PostMapping("/blood-type")
    public String bloodType(@PathVariable String area, @PathVariable Long id,
                            @RequestParam(required = false) String bloodType, RedirectAttributes redirect) {
        profiles.updateBloodType(id, bloodType);
        return backToPatient(area, id, "Кръвната група е записана.", redirect);
    }

    private static String backToPatient(String area, Long id, String message, RedirectAttributes redirect) {
        redirect.addFlashAttribute("message", message);
        return "redirect:/" + area + "/patients/" + id;
    }
}
