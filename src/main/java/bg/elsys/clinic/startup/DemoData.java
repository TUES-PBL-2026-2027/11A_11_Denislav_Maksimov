package bg.elsys.clinic.startup;

import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.service.AccountService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.StaffService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.EnumSet;

/**
 * Sample staff and one patient for trying the system. Runs only with the "demo" profile
 * (java -jar ... --spring.profiles.active=demo). Every demo password is listed in the README.
 */
@Component
@Profile("demo")
public class DemoData implements ApplicationRunner {

    private static final LocalTime OPENS = LocalTime.of(8, 0);
    private static final LocalTime CLOSES = LocalTime.of(16, 0);

    private final AccountService accounts;
    private final StaffService staff;
    private final PatientService patients;

    public DemoData(AccountService accounts, StaffService staff, PatientService patients) {
        this.accounts = accounts;
        this.staff = staff;
        this.patients = patients;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (accounts.findByUsername("doctor1").isPresent()) {
            return;
        }
        Staff doctor = staff.register(new StaffService.Registration("doctor1", "demo-doctor-2026", Role.DOCTOR,
                "Мария", "Петрова", "Общопрактикуващ лекар", "0888000001", "doctor1@clinic.example"));
        for (DayOfWeek day : EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY)) {
            staff.setWorkingHours(doctor.getId(), day, OPENS, CLOSES);
        }
        staff.register(new StaffService.Registration("nurse1", "demo-nurse-2026", Role.NURSE,
                "Елена", "Иванова", null, "0888000002", null));
        staff.register(new StaffService.Registration("reception1", "demo-reception-2026", Role.RECEPTIONIST,
                "Станка", "Георгиева", null, "0888000003", null));
        staff.register(new StaffService.Registration("cashier1", "demo-cashier-2026", Role.CASHIER,
                "Виктор", "Колев", null, "0888000004", null));
        patients.register(new PatientService.Registration("8001010008", "Иван", "Димитров", "0888111222",
                InsuranceStatus.INSURED, "patient1", "demo-patient-2026"));
    }
}
