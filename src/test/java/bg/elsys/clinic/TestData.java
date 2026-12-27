package bg.elsys.clinic;

import bg.elsys.clinic.domain.Egn;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.StaffService;

import java.security.SecureRandom;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Creates staff and patients with unique usernames and valid ЕГН numbers, so that tests can share one database.
 */
public final class TestData {

    public static final String PASSWORD = "test-password-2026";
    private static final SecureRandom RANDOM = new SecureRandom();

    private TestData() {
    }

    public static String uniqueName(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    /** A random but valid ЕГN for a man born in 1970–1999. */
    public static String validEgn() {
        int year = 70 + RANDOM.nextInt(30);
        int month = 1 + RANDOM.nextInt(12);
        int day = 1 + RANDOM.nextInt(28);
        int serial = RANDOM.nextInt(1000);
        String nine = String.format("%02d%02d%02d%03d", year, month, day, serial);
        return nine + Egn.controlDigit(nine + "0");
    }

    public static Staff doctor(StaffService staff, String username) {
        Staff doctor = staff.register(new StaffService.Registration(username, PASSWORD, Role.DOCTOR,
                "Мария", "Петрова", "Общопрактикуващ", "0888000111", null));
        for (DayOfWeek day : DayOfWeek.values()) {
            if (day.getValue() <= 5) {
                staff.setWorkingHours(doctor.getId(), day, LocalTime.of(8, 0), LocalTime.of(16, 0));
            }
        }
        return doctor;
    }

    public static Patient patient(PatientService patients, String username, InsuranceStatus insurance) {
        return patients.register(new PatientService.Registration(validEgn(), "Иван", "Димитров", "0888222333",
                insurance, username, PASSWORD));
    }
}
