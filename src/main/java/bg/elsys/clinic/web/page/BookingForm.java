package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.ServiceItem;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.ScheduleService;
import bg.elsys.clinic.service.StaffService;
import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Fills the booking form and the page for moving an appointment. The patient and the reception desk
 * use the same form, so they always see the same free times.
 */
@Component
class BookingForm {

    private final StaffService staff;
    private final CatalogService catalog;
    private final ScheduleService schedule;
    private final Clock clock;

    BookingForm(StaffService staff, CatalogService catalog, ScheduleService schedule, Clock clock) {
        this.staff = staff;
        this.catalog = catalog;
        this.schedule = schedule;
        this.clock = clock;
    }

    /** The lists of the form, and the free times once a doctor, a service and a day are chosen. */
    void fill(Model model, String doctorId, String serviceId, String date, Staff suggestedDoctor) {
        Long doctor = Inputs.optionalId(doctorId);
        BookingChoice choice = BookingChoice.parse(serviceId);
        LocalDate day = Inputs.optionalDate(date);
        model.addAttribute("doctors", staff.doctors());
        model.addAttribute("services", catalog.services());
        model.addAttribute("packages", catalog.packages());
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("now", LocalDateTime.now(clock));
        model.addAttribute("chosenDoctorId", doctor != null ? doctor
                : suggestedDoctor != null ? suggestedDoctor.getId() : null);
        model.addAttribute("chosenDate", day);
        if (choice != null) {
            model.addAttribute("chosenItem", BookingChoice.valueOf(choice.find(catalog)));
        }
        if (doctor != null && choice != null && day != null) {
            model.addAttribute("slots", schedule.freeSlots(staff.get(doctor), choice.find(catalog), day));
        }
    }

    /** The page for moving an appointment to another time with the same doctor. */
    String reschedule(Model model, Appointment appointment, String date, String backUrl, String url) {
        LocalDate chosen = Inputs.optionalDate(date);
        LocalDate day = chosen != null ? chosen : appointment.getStartsAt().toLocalDate();
        ServiceItem item = appointment.getService();
        model.addAttribute("appointment", appointment);
        model.addAttribute("today", LocalDate.now(clock));
        model.addAttribute("chosenDate", day);
        model.addAttribute("slots", schedule.freeSlots(appointment.getDoctor(), item, day));
        model.addAttribute("backUrl", backUrl);
        model.addAttribute("url", url);
        return "reschedule";
    }
}
