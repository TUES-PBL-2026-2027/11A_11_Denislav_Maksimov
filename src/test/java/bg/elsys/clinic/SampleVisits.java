package bg.elsys.clinic;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.MedicalService;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.UserAccount;
import bg.elsys.clinic.domain.Visit;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Objects for unit tests that need no database. Their ids are set by hand, as the database would do. */
public final class SampleVisits {

    /** A Thursday morning. */
    public static final LocalDateTime START = LocalDateTime.of(2026, 12, 3, 9, 0);
    public static final MedicalService CONSULTATION = new MedicalService("GP-CONS", "Преглед", 20, 60);
    public static final long PATIENT_ID = 7L;
    public static final long DOCTOR_ID = 3L;

    private SampleVisits() {
    }

    public static Staff doctor(long id) {
        return withId(new Staff(new UserAccount("doc" + id, "hash", Role.DOCTOR), "Мария", "Петрова", null, "0888", null),
                id);
    }

    public static Patient patient() {
        return withId(new Patient("enc", "hmac", "Иван", "Димитров", "0888", InsuranceStatus.INSURED), PATIENT_ID);
    }

    public static Appointment appointment() {
        return withId(Appointment.book(patient(), doctor(DOCTOR_ID), CONSULTATION, START), 11L);
    }

    public static Visit open() {
        Appointment appointment = appointment();
        appointment.confirm();
        return withId(new Visit(appointment), 21L);
    }

    public static Clock clockAt(LocalDateTime now) {
        ZoneId zone = ZoneId.systemDefault();
        return Clock.fixed(now.atZone(zone).toInstant(), zone);
    }

    public static <T> T withId(T entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
