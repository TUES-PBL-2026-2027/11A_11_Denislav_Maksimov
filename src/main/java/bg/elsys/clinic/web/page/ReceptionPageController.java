package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.MedicalService;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.ScheduleService;
import bg.elsys.clinic.service.StaffService;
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

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** The reception desk: registering patients, booking, confirming arrivals and the waiting list. */
@Controller
@RequestMapping("/reception")
public class ReceptionPageController {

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
    private final StaffService staff;
    private final CatalogService catalog;
    private final AppointmentService appointments;
    private final ScheduleService schedule;
    private final WaitlistService waitlist;
    private final Clock clock;

    public ReceptionPageController(PatientService patients, StaffService staff,
                                   CatalogService catalog, AppointmentService appointments,
                                   ScheduleService schedule, WaitlistService waitlist, Clock clock) {
        this.patients = patients;
        this.staff = staff;
        this.catalog = catalog;
        this.appointments = appointments;
        this.schedule = schedule;
        this.waitlist = waitlist;
        this.clock = clock;
    }

    @GetMapping({"", "/"})
    public String home(@RequestParam(required = false) String q, Model model) {
        LocalDate today = LocalDate.now(clock);
        List<Appointment> todays = new ArrayList<>();
        for (Staff doctor : staff.doctors()) {
            todays.addAll(appointments.forDoctorOnDay(doctor, today));
        }
        model.addAttribute("today", today);
        model.addAttribute("todays", todays);
        if (q != null && !q.isBlank()) {
            model.addAttribute("q", q.trim());
            model.addAttribute("results", patients.search(q.trim()));
        }
        model.addAttribute("insuranceStatuses", InsuranceStatus.values());
        return "reception/home";
    }

    @PostMapping("/patients")
    public String register(@Valid @ModelAttribute("form") PatientForm form, BindingResult binding,
                           RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("error", "Проверете полетата: всички са задължителни, а потребителското име "
                    + "е от 3 до 32 латински букви, цифри или _ . -, а паролата е поне 8 символа.");
            return "redirect:/reception";
        }
        Patient patient = patients.register(new PatientService.Registration(form.egn(), form.firstName(),
                form.lastName(), form.phone(), InsuranceStatus.valueOf(form.insuranceStatus()),
                form.username(), form.password()));
        redirect.addFlashAttribute("message", "Пациентът е регистриран.");
        return "redirect:/reception/patients/" + patient.getId();
    }

    @GetMapping("/patients/{id}")
    public String patient(@PathVariable Long id, @RequestParam(required = false) String doctorId,
                          @RequestParam(required = false) String serviceId,
                          @RequestParam(required = false) String date, Model model) {
        Patient patient = patients.openFile(id);
        model.addAttribute("patient", patient);
        model.addAttribute("maskedEgn", patients.maskedEgn(patient));
        model.addAttribute("appointments", appointments.forPatient(patient));
        model.addAttribute("doctors", staff.doctors());
        model.addAttribute("services", catalog.services());
        Long chosenDoctor = Inputs.optionalId(doctorId);
        Long chosenService = Inputs.optionalId(serviceId);
        LocalDate day = Inputs.optionalDate(date);
        if (chosenDoctor != null && chosenService != null && day != null) {
            Staff doctor = staff.get(chosenDoctor);
            MedicalService service = catalog.service(chosenService);
            List<LocalDateTime> free = schedule.freeSlots(doctor, service, day);
            model.addAttribute("chosenDoctor", doctor);
            model.addAttribute("chosenService", service);
            model.addAttribute("chosenDate", day);
            model.addAttribute("slots", free);
        }
        return "reception/patient";
    }

    @PostMapping("/patients/{id}/appointments")
    public String book(@PathVariable Long id, @RequestParam String doctorId, @RequestParam String serviceId,
                       @RequestParam String startsAt, RedirectAttributes redirect) {
        appointments.book(id, Inputs.requiredId(doctorId, "лекар"), Inputs.requiredId(serviceId, "услуга"),
                Inputs.requiredDateTime(startsAt, "час"));
        redirect.addFlashAttribute("message", "Часът е записан.");
        return "redirect:/reception/patients/" + id;
    }

    @PostMapping("/appointments/{id}/confirm")
    public String confirm(@PathVariable Long id, @RequestParam Long patientId, RedirectAttributes redirect) {
        appointments.confirm(id);
        redirect.addFlashAttribute("message", "Часът е потвърден.");
        return "redirect:/reception/patients/" + patientId;
    }

    @PostMapping("/appointments/{id}/no-show")
    public String noShow(@PathVariable Long id, @RequestParam Long patientId, RedirectAttributes redirect) {
        appointments.markNoShow(id);
        redirect.addFlashAttribute("message", "Часът е отбелязан като неявяване.");
        return "redirect:/reception/patients/" + patientId;
    }

    @PostMapping("/patients/{id}/waitlist")
    public String waitlist(@PathVariable Long id, @RequestParam String doctorId, @RequestParam String date,
                           RedirectAttributes redirect) {
        Patient patient = patients.getPatient(id);
        waitlist.join(patient, Inputs.requiredId(doctorId, "лекар"), Inputs.requiredDate(date, "дата"));
        redirect.addFlashAttribute("message", "Пациентът е записан в списъка за чакане.");
        return "redirect:/reception/patients/" + id;
    }
}
