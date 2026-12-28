package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AppointmentStatus;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.StaffService;
import bg.elsys.clinic.service.VisitService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The doctor's appointments for a day or for a week. */
@Controller
@RequestMapping("/doctor")
public class DoctorSchedulePageController {

    private final StaffService staff;
    private final AppointmentService appointments;
    private final VisitService visits;
    private final Clock clock;

    DoctorSchedulePageController(StaffService staff, AppointmentService appointments, VisitService visits,
                                 Clock clock) {
        this.staff = staff;
        this.appointments = appointments;
        this.visits = visits;
        this.clock = clock;
    }

    @GetMapping({"", "/"})
    public String day(Authentication auth, @RequestParam(required = false) String date, Model model) {
        Staff doctor = me(auth);
        LocalDate today = LocalDate.now(clock);
        LocalDate day = Inputs.dateOr(date, today);
        List<Appointment> ofDay = appointments.forDoctorOnDay(doctor, day);
        model.addAttribute("doctor", doctor);
        model.addAttribute("day", day);
        model.addAttribute("isToday", day.equals(today));
        model.addAttribute("appointments", ofDay);
        model.addAttribute("visitIds", visits.visitIdsByAppointment(ofDay));
        return "doctor/home";
    }

    /** The week, Monday to Sunday, that contains the chosen day. */
    @GetMapping("/week")
    public String week(Authentication auth, @RequestParam(required = false) String date, Model model) {
        Staff doctor = me(auth);
        LocalDate monday = Inputs.dateOr(date, LocalDate.now(clock))
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.with(TemporalAdjusters.next(DayOfWeek.SUNDAY));
        Map<LocalDate, List<Appointment>> byDay = appointments.forDoctorBetween(doctor, monday, sunday).stream()
                .filter(appointment -> appointment.getStatus() != AppointmentStatus.CANCELLED)
                .collect(Collectors.groupingBy(appointment -> appointment.getStartsAt().toLocalDate()));
        model.addAttribute("doctor", doctor);
        model.addAttribute("monday", monday);
        model.addAttribute("sunday", sunday);
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("days", monday.datesUntil(sunday.plusDays(1)).toList());
        model.addAttribute("byDay", byDay);
        model.addAttribute("hours", staff.workingHoursOf(doctor.getId()).stream()
                .collect(Collectors.toMap(WorkingHours::getDayOfWeek, hours -> hours)));
        model.addAttribute("absences", staff.unavailabilityOf(doctor.getId()).stream()
                .filter(absence -> absence.overlaps(monday.atStartOfDay(), sunday.plusDays(1).atStartOfDay()))
                .toList());
        return "doctor/week";
    }

    private Staff me(Authentication auth) {
        return staff.getByUsername(auth.getName());
    }
}
