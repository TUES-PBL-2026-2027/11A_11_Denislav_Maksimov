package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Unavailability;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.service.AccountService;
import bg.elsys.clinic.service.AuditService;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.ReportService;
import bg.elsys.clinic.service.StaffService;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Administration: staff and working hours, the price list, catalogs, reports and the access log. */
@Controller
@RequestMapping("/admin")
public class AdminPageController {

    private final StaffService staff;
    private final CatalogService catalog;
    private final ReportService reports;
    private final PatientService patients;
    private final AuditService audit;
    private final PatientSearch search;
    private final AccountService accounts;

    AdminPageController(StaffService staff, CatalogService catalog, ReportService reports, PatientService patients,
                        AuditService audit, PatientSearch search, AccountService accounts) {
        this.staff = staff;
        this.catalog = catalog;
        this.reports = reports;
        this.patients = patients;
        this.audit = audit;
        this.search = search;
        this.accounts = accounts;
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
        model.addAttribute("today", LocalDate.now());
        return "admin/home";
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

    @PostMapping("/staff/{id}/unavailability/{absenceId}/remove")
    public String removeUnavailability(@PathVariable Long id, @PathVariable Long absenceId,
                                       RedirectAttributes redirect) {
        staff.removeUnavailability(id, absenceId);
        redirect.addFlashAttribute("message", "Отсъствието е премахнато.");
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

    @PostMapping("/services")
    public String addService(@RequestParam String code, @RequestParam String name, @RequestParam String durationMin,
                             @RequestParam String nhifCoveragePct, @RequestParam String price,
                             @RequestParam String validFrom, RedirectAttributes redirect) {
        catalog.addService(code.trim(), name.trim(), Inputs.requiredInt(durationMin, "продължителност"),
                Inputs.requiredInt(nhifCoveragePct, "процент покритие от НЗОК"),
                Inputs.requiredPrice(price), Inputs.requiredDate(validFrom, "дата от кога важи"));
        redirect.addFlashAttribute("message", "Услугата е добавена.");
        return "redirect:/admin";
    }

    @PostMapping("/services/{id}/prices")
    public String addPrice(@PathVariable Long id, @RequestParam String price, @RequestParam String validFrom,
                           RedirectAttributes redirect) {
        catalog.addPrice(id, Inputs.requiredPrice(price), Inputs.requiredDate(validFrom, "дата от кога важи"));
        redirect.addFlashAttribute("message", "Новата цена е записана.");
        return "redirect:/admin";
    }

    @PostMapping("/packages")
    public String addPackage(@RequestParam String code, @RequestParam String name,
                             @RequestParam(required = false) List<Long> serviceIds, RedirectAttributes redirect) {
        catalog.createPackage(code.trim(), name.trim(), serviceIds == null ? List.of() : serviceIds);
        redirect.addFlashAttribute("message", "Пакетът е създаден.");
        return "redirect:/admin";
    }

    @PostMapping("/medicines")
    public String addMedicine(@RequestParam String name, @RequestParam String activeSubstance,
                              RedirectAttributes redirect) {
        catalog.addMedicine(name.trim(), activeSubstance.trim());
        redirect.addFlashAttribute("message", "Лекарството е добавено.");
        return "redirect:/admin";
    }

    @PostMapping("/interactions")
    public String addInteraction(@RequestParam Long medicineAId, @RequestParam Long medicineBId,
                                 @RequestParam String warning, RedirectAttributes redirect) {
        catalog.addInteraction(medicineAId, medicineBId, warning.trim());
        redirect.addFlashAttribute("message", "Взаимодействието е записано.");
        return "redirect:/admin";
    }

    @PostMapping("/lab-tests")
    public String addLabTest(@RequestParam String code, @RequestParam String name, @RequestParam String unit,
                             @RequestParam(required = false) String refMin,
                             @RequestParam(required = false) String refMax, RedirectAttributes redirect) {
        catalog.addLabTest(code.trim(), name.trim(), unit.trim(), Inputs.optionalDecimal(refMin),
                Inputs.optionalDecimal(refMax));
        redirect.addFlashAttribute("message", "Видът анализ е добавен.");
        return "redirect:/admin";
    }

    /** A report on the page, or the same report exported when a format is given. */
    @GetMapping("/reports")
    public Object report(@RequestParam(defaultValue = "visits") String kind,
                         @RequestParam(required = false) String from, @RequestParam(required = false) String to,
                         @RequestParam(required = false) String format, Model model) {
        LocalDate start = Inputs.optionalDate(from);
        LocalDate end = Inputs.optionalDate(to);
        start = start != null ? start : LocalDate.now().withDayOfMonth(1);
        end = end != null ? end : LocalDate.now();
        Report report = switch (kind) {
            case "visits" -> reports.visitsPerDoctor(start, end);
            case "diagnoses" -> reports.topDiagnoses(start, end, 20);
            case "revenue" -> reports.revenue(start, end);
            case "workload" -> reports.workload(start, end);
            default -> throw new IllegalArgumentException("Непознат отчет: " + kind);
        };
        if (format != null && !format.isBlank()) {
            ReportFormat chosen = ReportFormat.valueOf(format);
            byte[] content = reports.export(report, chosen);
            String fileName = kind + "-" + start + "-" + end + "." + chosen.extension();
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(chosen.contentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + fileName + "\"")
                    .body(content);
        }
        model.addAttribute("report", report);
        model.addAttribute("kind", kind);
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        model.addAttribute("formats", ReportFormat.values());
        return "admin/report";
    }

    @GetMapping("/access-log")
    public String accessLog(@RequestParam(required = false) String patientId,
                            @RequestParam(required = false) String q, Model model) {
        model.addAttribute("search", true);
        if (q != null && !q.isBlank()) {
            model.addAttribute("q", q.trim());
            model.addAttribute("results", patients.search(q.trim()));
        }
        Long id = Inputs.optionalId(patientId);
        if (id != null) {
            model.addAttribute("patient", patients.getPatient(id));
            model.addAttribute("entries", audit.entriesForPatient(id));
        }
        return "access-log";
    }

    @PostMapping("/access-log/search")
    public String searchAccessLog(@RequestParam String q, RedirectAttributes redirect) {
        return search.search(q, "/admin/access-log", "/admin/access-log?patientId=", redirect);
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
