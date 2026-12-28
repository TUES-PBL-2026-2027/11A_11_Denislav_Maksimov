package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.service.AppointmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;

/** The reception desk's start page: today's appointments, the patient search. */
@Controller
@RequestMapping("/reception")
public class ReceptionPageController {

    private final AppointmentService appointments;
    private final PatientSearch search;
    private final Clock clock;

    ReceptionPageController(AppointmentService appointments, PatientSearch search, Clock clock) {
        this.appointments = appointments;
        this.search = search;
        this.clock = clock;
    }

    @GetMapping({"", "/"})
    public String home(@RequestParam(required = false) String q, Model model) {
        LocalDate today = LocalDate.now(clock);
        model.addAttribute("today", today);
        model.addAttribute("todays", appointments.ofAllDoctorsOn(today));
        search.fill(model, q);
        model.addAttribute("insuranceStatuses", InsuranceStatus.values());
        return "reception/home";
    }

    @PostMapping("/search")
    public String search(@RequestParam String q, RedirectAttributes redirect) {
        return search.search(q, "/reception", "/reception/patients/", redirect);
    }
}
