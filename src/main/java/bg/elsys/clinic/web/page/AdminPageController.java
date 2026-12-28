package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Unavailability;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.StaffService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The administrator's start page with every form for staff and catalogs. */
@Controller
@RequestMapping("/admin")
public class AdminPageController {

    private final StaffService staff;
    private final CatalogService catalog;
    private final Clock clock;

    AdminPageController(StaffService staff, CatalogService catalog, Clock clock) {
        this.staff = staff;
        this.catalog = catalog;
        this.clock = clock;
    }

    @GetMapping({"", "/"})
    public String home(Model model) {
        List<Staff> everyone = staff.all();
        model.addAttribute("staff", everyone);
        Map<Long, List<WorkingHours>> hours = new HashMap<>();
        Map<Long, List<Unavailability>> absences = new HashMap<>();
        for (Staff doctor : everyone) {
            if (doctor.getRole() == Role.DOCTOR) {
                hours.put(doctor.getId(), staff.workingHoursOf(doctor.getId()));
                absences.put(doctor.getId(), staff.unavailabilityOf(doctor.getId()));
            }
        }
        model.addAttribute("hours", hours);
        model.addAttribute("absences", absences);
        model.addAttribute("services", catalog.services());
        model.addAttribute("packages", catalog.packages());
        model.addAttribute("medicines", catalog.medicines());
        model.addAttribute("labTests", catalog.labTests());
        model.addAttribute("roles", Role.values());
        model.addAttribute("days", dayNames());
        model.addAttribute("today", LocalDate.now(clock));
        return "admin/home";
    }

    /** The days of the week in Bulgarian, Monday first. */
    private static Map<DayOfWeek, String> dayNames() {
        Map<DayOfWeek, String> names = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : DayOfWeek.values()) {
            names.put(day, day.getDisplayName(TextStyle.FULL_STANDALONE, Locale.forLanguageTag("bg")));
        }
        return names;
    }
}
