package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.service.AccountService;
import bg.elsys.clinic.service.StaffService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;

/** Employees: their accounts, working hours, absences. */
@Controller
@RequestMapping("/admin")
public class StaffPageController {

    private final StaffService staff;
    private final AccountService accounts;

    StaffPageController(StaffService staff, AccountService accounts) {
        this.staff = staff;
        this.accounts = accounts;
    }

    @PostMapping("/staff")
    public String registerStaff(@RequestParam String username, @RequestParam String password,
                                @RequestParam String role, @RequestParam String firstName,
                                @RequestParam String lastName, @RequestParam(required = false) String specialty,
                                @RequestParam String phone, @RequestParam(required = false) String email,
                                RedirectAttributes redirect) {
        staff.register(new StaffService.Registration(username.trim(), password, Role.valueOf(role),
                firstName.trim(), lastName.trim(), Inputs.optionalText(specialty), phone.trim(),
                Inputs.optionalText(email)));
        redirect.addFlashAttribute("message", "Служителят е добавен.");
        return "redirect:/admin";
    }

    @PostMapping("/staff/{id}/hours")
    public String hours(@PathVariable Long id, @RequestParam String day, @RequestParam String start,
                        @RequestParam String end, RedirectAttributes redirect) {
        staff.setWorkingHours(id, DayOfWeek.valueOf(day),
                Inputs.requiredTime(start, "начало"), Inputs.requiredTime(end, "край"));
        redirect.addFlashAttribute("message", "Работното време е записано.");
        return "redirect:/admin";
    }

    @PostMapping("/staff/{id}/hours/{day}/remove")
    public String dayOff(@PathVariable Long id, @PathVariable DayOfWeek day, RedirectAttributes redirect) {
        staff.removeWorkingHours(id, day);
        redirect.addFlashAttribute("message", "Денят вече е почивен.");
        return "redirect:/admin";
    }

    @PostMapping("/staff/{id}/unavailability")
    public String unavailable(@PathVariable Long id, @RequestParam String startsAt, @RequestParam String endsAt,
                              @RequestParam(required = false) String reason, RedirectAttributes redirect) {
        staff.addUnavailability(id, Inputs.requiredDateTime(startsAt, "начало"),
                Inputs.requiredDateTime(endsAt, "край"), Inputs.optionalText(reason));
        redirect.addFlashAttribute("message", "Отсъствието е записано.");
        return "redirect:/admin";
    }

    @PostMapping("/staff/{id}/unavailability/{absenceId}/remove")
    public String removeUnavailability(@PathVariable Long id, @PathVariable Long absenceId,
                                       RedirectAttributes redirect) {
        staff.removeUnavailability(id, absenceId);
        redirect.addFlashAttribute("message", "Отсъствието е премахнато.");
        return "redirect:/admin";
    }

    @PostMapping("/staff/{id}/active")
    public String active(@PathVariable Long id, @RequestParam boolean active, RedirectAttributes redirect) {
        staff.setActive(id, active);
        redirect.addFlashAttribute("message", active ? "Служителят е активиран." : "Служителят е деактивиран.");
        return "redirect:/admin";
    }

    @PostMapping("/password")
    public String resetPassword(@RequestParam String username, @RequestParam String password,
                                RedirectAttributes redirect) {
        accounts.resetPassword(username, password);
        redirect.addFlashAttribute("message", "Новата парола на " + username.trim()
                + " е записана. Потребителят може да я смени от „Моят профил“.");
        return "redirect:/admin";
    }
}
