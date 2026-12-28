package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.MedicalProfileService;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Shows the medical profile with its forms on the nurse's and on the doctor's page.
 * {@link MedicalProfilePageController} receives them.
 */
@Component
class MedicalProfileForms {

    private final MedicalProfileService profiles;
    private final CatalogService catalog;

    MedicalProfileForms(MedicalProfileService profiles, CatalogService catalog) {
        this.profiles = profiles;
        this.catalog = catalog;
    }

    /** @param url the address of the patient's page, to which the forms are sent */
    void fill(Model model, Patient patient, String url) {
        model.addAttribute("allergies", profiles.allergiesOf(patient));
        model.addAttribute("conditions", profiles.conditionsOf(patient));
        model.addAttribute("severities", Severity.values());
        model.addAttribute("bloodTypes", Patient.BLOOD_TYPES);
        model.addAttribute("medicines", catalog.medicines());
        model.addAttribute("profileUrl", url);
    }
}
