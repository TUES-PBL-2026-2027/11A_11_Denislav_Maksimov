package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.WaitlistService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** A patient's file at the reception desk: registration, contacts, insurance. */
@Controller
@RequestMapping("/reception/patients")
public class ReceptionPatientPageController {

    /** The fields of the registration form, checked before anything is saved. */
    public record PatientForm(
            @NotBlank @Size(max = 10) String egn,
            @NotBlank @Size(max = 60) String firstName,
            @NotBlank @Size(max = 60) String lastName,
            @NotBlank @Size(max = 20) String phone,
            @NotBlank String insuranceStatus,
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_.-]{3,32}") String username,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    private final PatientService patients;
    private final AppointmentService appointments;
    private final BookingForm booking;
    private final WaitlistService waitlist;

    ReceptionPatientPageController(PatientService patients, AppointmentService appointments,
                                   BookingForm booking, WaitlistService waitlist) {
        this.patients = patients;
        this.appointments = appointments;
        this.booking = booking;
        this.waitlist = waitlist;
    }

    @PostMapping
    public String register(@Valid @ModelAttribute("form") PatientForm form, BindingResult binding,
                           RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", "Проверете полетата: всички са задължителни, а потребителското име "
                    + "е от 3 до 32 латински букви, цифри или _ . -, а паролата е поне 8 символа.");
            return backToForm(form, redirect);
        }
        Patient patient;
        try {
            patient = patients.register(new PatientService.Registration(form.egn().trim(), form.firstName(),
                    form.lastName(), form.phone(), InsuranceStatus.valueOf(form.insuranceStatus()),
                    form.username(), form.password()));
        } catch (DomainRuleViolation | IllegalArgumentException refused) {
            redirect.addFlashAttribute("error", refused.getMessage());
            return backToForm(form, redirect);
        }
        redirect.addFlashAttribute("message", "Пациентът е регистриран.");
        return "redirect:/reception/patients/" + patient.getId();
    }

    /** Keeps what was typed, so that one mistake does not mean typing everything again. The password is left out. */
    private static String backToForm(PatientForm form, RedirectAttributes redirect) {
        redirect.addFlashAttribute("typed", new PatientForm(form.egn(), form.firstName(), form.lastName(),
                form.phone(), form.insuranceStatus(), form.username(), null));
        return "redirect:/reception";
    }

    @GetMapping("/{id}")
    public String patient(@PathVariable Long id, @RequestParam(required = false) String doctorId,
                          @RequestParam(required = false) String serviceId,
                          @RequestParam(required = false) String date, Model model) {
        Patient patient = patients.openFile(id);
        model.addAttribute("patient", patient);
        model.addAttribute("maskedEgn", patients.maskedEgn(patient));
        model.addAttribute("appointments", appointments.forPatient(patient));
        model.addAttribute("waiting", waitlist.entriesOf(patient));
        model.addAttribute("insuranceStatuses", InsuranceStatus.values());
        booking.fill(model, doctorId, serviceId, date, patient.getPersonalDoctor());
        return "reception/patient";
    }

    @PostMapping("/{id}/contact")
    public String contact(@PathVariable Long id, @RequestParam String phone,
                          @RequestParam(required = false) String email,
                          @RequestParam(required = false) String address,
                          @RequestParam(required = false) String emergencyContact, RedirectAttributes redirect) {
        patients.updateContact(id, phone, email, address, emergencyContact);
        redirect.addFlashAttribute("message", "Данните за контакт са записани.");
        return "redirect:/reception/patients/" + id;
    }

    @PostMapping("/{id}/insurance")
    public String insurance(@PathVariable Long id, @RequestParam InsuranceStatus insuranceStatus,
                            @RequestParam(required = false) String personalDoctorId, RedirectAttributes redirect) {
        patients.updateInsuranceAndDoctor(id, insuranceStatus, Inputs.optionalId(personalDoctorId));
        redirect.addFlashAttribute("message", "Осигуряването и личният лекар са записани.");
        return "redirect:/reception/patients/" + id;
    }
}
