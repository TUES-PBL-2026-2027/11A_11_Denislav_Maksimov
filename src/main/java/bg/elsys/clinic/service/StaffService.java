package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Unavailability;
import bg.elsys.clinic.domain.UserAccount;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.StaffRepository;
import bg.elsys.clinic.repository.UnavailabilityRepository;
import bg.elsys.clinic.repository.WorkingHoursRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Manages employees, their working hours and their periods of absence.
 */
@Service
public class StaffService {

    /** The data needed to create an employee and their sign-in account. */
    public record Registration(String username, String password, Role role, String firstName, String lastName,
                               String specialty, String phone, String email) {
    }

    private final StaffRepository staff;
    private final WorkingHoursRepository workingHours;
    private final UnavailabilityRepository unavailability;
    private final AppointmentRepository appointments;
    private final AccountService accounts;

    public StaffService(StaffRepository staff, WorkingHoursRepository workingHours,
                        UnavailabilityRepository unavailability, AppointmentRepository appointments,
                        AccountService accounts) {
        this.staff = staff;
        this.workingHours = workingHours;
        this.unavailability = unavailability;
        this.appointments = appointments;
        this.accounts = accounts;
    }

    @Transactional
    public Staff register(Registration data) {
        if (data.role() == null || data.role() == Role.PATIENT) {
            throw new IllegalArgumentException("Служителят трябва да има служебна роля");
        }
        UserAccount account = accounts.createAccount(data.username(), data.password(), data.role());
        return staff.save(new Staff(account, data.firstName(), data.lastName(), data.specialty(),
                data.phone(), data.email()));
    }

    @Transactional(readOnly = true)
    public List<Staff> doctors() {
        return staff.findActiveByRole(Role.DOCTOR);
    }

    @Transactional(readOnly = true)
    public List<Staff> all() {
        return staff.findAll();
    }

    @Transactional(readOnly = true)
    public Staff get(Long staffId) {
        return staff.findById(staffId)
                .orElseThrow(() -> new DomainRuleViolation("Служителят не е намерен"));
    }

    @Transactional(readOnly = true)
    public Staff getByUsername(String username) {
        return accounts.findByUsername(username)
                .flatMap(staff::findByUserAccount)
                .orElseThrow(() -> new DomainRuleViolation("Към този акаунт няма служебен профил"));
    }

    /** Sets the hours for one day, replacing the hours that were there before. */
    @Transactional
    public WorkingHours setWorkingHours(Long staffId, DayOfWeek day, LocalTime start, LocalTime end) {
        Staff employee = get(staffId);
        workingHours.findByStaffAndDayOfWeek(employee, day).ifPresent(workingHours::delete);
        workingHours.flush();
        return workingHours.save(new WorkingHours(employee, day, start, end));
    }

    @Transactional(readOnly = true)
    public List<WorkingHours> workingHoursOf(Long staffId) {
        return workingHours.findByStaff(get(staffId));
    }

    /**
     * Blocks a period, for example leave. It is refused when an active appointment already falls in it,
     * because those patients must be moved first.
     */
    @Transactional
    public Unavailability addUnavailability(Long staffId, LocalDateTime start, LocalDateTime end, String reason) {
        Staff employee = get(staffId);
        if (!appointments.findActiveOverlapping(employee, start, end, 0L).isEmpty()) {
            throw new DomainRuleViolation("В този период има записани часове. Пренасрочете ги първо.");
        }
        return unavailability.save(new Unavailability(employee, start, end, reason));
    }

    @Transactional(readOnly = true)
    public List<Unavailability> unavailabilityOf(Long staffId) {
        return unavailability.findByStaffOrderByStartsAtAsc(get(staffId));
    }

    /** A deactivated employee keeps their history, but gets no new appointments. */
    @Transactional
    public void setActive(Long staffId, boolean active) {
        Staff employee = get(staffId);
        if (active) {
            employee.activate();
        } else {
            employee.deactivate();
        }
    }
}
