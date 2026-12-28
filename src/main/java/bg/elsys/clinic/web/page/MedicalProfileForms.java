package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.MedicalProfileService;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Allergies, chronic conditions and the blood type: the same forms on the nurse's and the doctor's page. */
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

    void addAllergy(Long patientId, String substance, Severity severity, RedirectAttributes redirect) {
        profiles.addAllergy(patientId, substance, severity);
        redirect.addFlashAttribute("message", "Алергията е записана.");
    }

    void removeAllergy(Long patientId, Long allergyId, RedirectAttributes redirect) {
        profiles.removeAllergy(patientId, allergyId);
        redirect.addFlashAttribute("message", "Алергията е премахната.");
    }

    void removeCondition(Long patientId, Long conditionId, RedirectAttributes redirect) {
        profiles.removeChronicCondition(patientId, conditionId);
        redirect.addFlashAttribute("message", "Заболяването е премахнато.");
    }

    void addCondition(Long patientId, String name, String sinceYear, RedirectAttributes redirect) {
        profiles.addChronicCondition(patientId, name, Inputs.optionalInt(sinceYear));
        redirect.addFlashAttribute("message", "Заболяването е записано.");
    }

    void updateBloodType(Long patientId, String bloodType, RedirectAttributes redirect) {
        profiles.updateBloodType(patientId, bloodType);
        redirect.addFlashAttribute("message", "Кръвната група е записана.");
    }
}
