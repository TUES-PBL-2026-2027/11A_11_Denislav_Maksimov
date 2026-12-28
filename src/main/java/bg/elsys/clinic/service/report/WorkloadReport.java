package bg.elsys.clinic.service.report;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AppointmentStatus;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Unavailability;
import bg.elsys.clinic.domain.WorkingHours;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.StaffRepository;
import bg.elsys.clinic.repository.UnavailabilityRepository;
import bg.elsys.clinic.repository.WorkingHoursRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

/** How much of the working time of each doctor was booked. Absences do not count as working time. */
@Component
@Order(4)
class WorkloadReport implements ManagementReport {

    private static final Set<AppointmentStatus> TAKES_TIME =
            EnumSet.of(AppointmentStatus.BOOKED, AppointmentStatus.CONFIRMED, AppointmentStatus.COMPLETED);
    private static final Locale BULGARIAN = Locale.forLanguageTag("bg");
    private static final double MINUTES_PER_HOUR = 60.0;
    private static final double PERCENT = 100.0;

    private final AppointmentRepository appointments;
    private final StaffRepository staff;
    private final WorkingHoursRepository workingHours;
    private final UnavailabilityRepository unavailability;

    WorkloadReport(AppointmentRepository appointments, StaffRepository staff,
                   WorkingHoursRepository workingHours, UnavailabilityRepository unavailability) {
        this.appointments = appointments;
        this.staff = staff;
        this.workingHours = workingHours;
        this.unavailability = unavailability;
    }

    @Override
    public String key() {
        return "workload";
    }

    @Override
    public String label() {
        return "Натовареност на лекарите";
    }

    @Override
    public Report build(ReportPeriod period) {
        Map<Long, List<Appointment>> booked = appointments
                .findWithStatusBetween(TAKES_TIME, period.start(), period.end()).stream()
                .collect(Collectors.groupingBy(appointment -> appointment.getDoctor().getId()));
        List<List<String>> rows = staff.findActiveByRole(Role.DOCTOR).stream()
                .map(doctor -> row(doctor, booked.getOrDefault(doctor.getId(), List.of()), period))
                .toList();
        return new Report(label() + " " + period.label(),
                List.of("Лекар", "Часове за прием", "Заето време (ч.)", "Работно време (ч.)", "Натовареност"), rows);
    }

    private List<String> row(Staff doctor, List<Appointment> booked, ReportPeriod period) {
        long bookedMinutes = booked.stream()
                .map(appointment -> Duration.between(appointment.getStartsAt(), appointment.getEndsAt()))
                .mapToLong(Duration::toMinutes)
                .sum();
        long workingMinutes = workingMinutes(doctor, period);
        return List.of(doctor.fullName(), String.valueOf(booked.size()), hours(bookedMinutes), hours(workingMinutes),
                share(bookedMinutes, workingMinutes));
    }

    private long workingMinutes(Staff doctor, ReportPeriod period) {
        Map<DayOfWeek, WorkingHours> week = workingHours.findByStaff(doctor).stream()
                .collect(Collectors.toMap(WorkingHours::getDayOfWeek, hours -> hours));
        List<Unavailability> absences = unavailability.findOverlapping(doctor, period.start(), period.end());
        return period.from().datesUntil(period.to().plusDays(1))
                .filter(day -> week.containsKey(day.getDayOfWeek()))
                .mapToLong(day -> presentMinutes(day, week.get(day.getDayOfWeek()), absences))
                .sum();
    }

    /** Counted minute by minute, so that absences that overlap each other are not taken out twice. */
    private static long presentMinutes(LocalDate day, WorkingHours hours, List<Unavailability> absences) {
        LocalDateTime start = day.atTime(hours.getStartTime());
        return LongStream.range(0, Duration.between(hours.getStartTime(), hours.getEndTime()).toMinutes())
                .mapToObj(start::plusMinutes)
                .filter(minute -> absences.stream()
                        .noneMatch(absence -> absence.overlaps(minute, minute.plusMinutes(1))))
                .count();
    }

    private static String hours(long minutes) {
        return String.format(BULGARIAN, "%.1f", minutes / MINUTES_PER_HOUR);
    }

    private static String share(long bookedMinutes, long workingMinutes) {
        return workingMinutes == 0 ? "—" : Math.round(PERCENT * bookedMinutes / workingMinutes) + "%";
    }
}
