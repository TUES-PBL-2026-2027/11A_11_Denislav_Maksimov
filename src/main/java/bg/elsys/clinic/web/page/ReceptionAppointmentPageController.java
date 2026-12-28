package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.WaitlistService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Everything the reception desk does with an appointment, the waiting list included. */
@Controller
@RequestMapping("/reception")
public class ReceptionAppointmentPageController {

    private final PatientService patients;
    private final AppointmentService appointments;
    private final BookingForm booking;
    private final WaitlistService waitlist;

    ReceptionAppointmentPageController(PatientService patients, AppointmentService appointments,
                                       BookingForm booking, WaitlistService waitlist) {
        this.patients = patients;
        this.appointments = appointments;
        this.booking = booking;
        this.waitlist = waitlist;
    }

    @PostMapping("/patients/{id}/appointments")
    public String book(@PathVariable Long id, @RequestParam String doctorId, @RequestParam String serviceId,
                       @RequestParam String startsAt, RedirectAttributes redirect) {
        BookingChoice.required(serviceId).book(appointments, id, Inputs.requiredId(doctorId, "лекар"),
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

    @PostMapping("/appointments/{id}/cancel")
    public String cancel(@PathVariable Long id, @RequestParam Long patientId, RedirectAttributes redirect) {
        appointments.cancel(id);
        redirect.addFlashAttribute("message", "Часът е отменен.");
        return "redirect:/reception/patients/" + patientId;
    }

    @GetMapping("/appointments/{id}/reschedule")
    public String rescheduleForm(@PathVariable Long id, @RequestParam(required = false) String date, Model model) {
        Appointment appointment = appointments.get(id);
        return booking.reschedule(model, appointment, date, "/reception/patients/" + appointment.getPatient().getId(),
                "/reception/appointments/" + id + "/reschedule");
    }

    @PostMapping("/appointments/{id}/reschedule")
    public String reschedule(@PathVariable Long id, @RequestParam String startsAt, RedirectAttributes redirect) {
        appointments.reschedule(id, Inputs.requiredDateTime(startsAt, "час"));
        redirect.addFlashAttribute("message", "Часът е пренасрочен.");
        return "redirect:/reception/patients/" + appointments.get(id).getPatient().getId();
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
