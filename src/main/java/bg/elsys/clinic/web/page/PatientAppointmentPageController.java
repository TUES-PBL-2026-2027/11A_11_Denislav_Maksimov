package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.WaitlistService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** A patient's own appointments, the waiting list included. */
@Controller
@RequestMapping("/patient")
public class PatientAppointmentPageController {

    private final PatientService patients;
    private final AppointmentService appointments;
    private final BookingForm booking;
    private final WaitlistService waitlist;

    PatientAppointmentPageController(PatientService patients, AppointmentService appointments,
                                     BookingForm booking, WaitlistService waitlist) {
        this.patients = patients;
        this.appointments = appointments;
        this.booking = booking;
        this.waitlist = waitlist;
    }

    @PostMapping("/book")
    public String book(Authentication auth, @RequestParam String doctorId, @RequestParam String serviceId,
                       @RequestParam String startsAt, RedirectAttributes redirect) {
        Patient patient = me(auth);
        BookingChoice.required(serviceId).book(appointments, patient.getId(), Inputs.requiredId(doctorId, "лекар"),
                Inputs.requiredDateTime(startsAt, "час"));
        redirect.addFlashAttribute("message", "Часът е записан.");
        return "redirect:/patient";
    }

    @PostMapping("/waitlist")
    public String waitlist(Authentication auth, @RequestParam String doctorId, @RequestParam String date,
                           RedirectAttributes redirect) {
        waitlist.join(me(auth), Inputs.requiredId(doctorId, "лекар"), Inputs.requiredDate(date, "дата"));
        redirect.addFlashAttribute("message", 
                "Записани сте в списъка за чакане. Ще получите съобщение, ако се освободи час.");
        return "redirect:/patient";
    }

    @GetMapping("/appointments/{id}/reschedule")
    public String rescheduleForm(Authentication auth, @PathVariable Long id,
                                 @RequestParam(required = false) String date, Model model) {
        return booking.reschedule(model, appointments.getOwn(id, me(auth).getId()), date, "/patient",
                "/patient/appointments/" + id + "/reschedule");
    }

    @PostMapping("/appointments/{id}/reschedule")
    public String reschedule(Authentication auth, @PathVariable Long id, @RequestParam String startsAt,
                             RedirectAttributes redirect) {
        appointments.rescheduleOwn(id, me(auth).getId(), Inputs.requiredDateTime(startsAt, "час"));
        redirect.addFlashAttribute("message", "Часът е пренасрочен.");
        return "redirect:/patient";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancel(Authentication auth, @PathVariable Long id, RedirectAttributes redirect) {
        appointments.cancelOwn(id, me(auth).getId());
        redirect.addFlashAttribute("message", "Часът е отменен.");
        return "redirect:/patient";
    }

    private Patient me(Authentication auth) {
        return patients.getByUsername(auth.getName());
    }
}
