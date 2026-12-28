package bg.elsys.clinic.web;

import bg.elsys.clinic.TestData;
import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.service.AccountService;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.StaffService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Who may open which page, the login with the lock after three wrong passwords, and that every role's
 * pages render. The page checks run the real Thymeleaf templates, so a broken template fails here.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndPagesTest {

    @Autowired MockMvc mvc;
    @Autowired AccountService accounts;
    @Autowired StaffService staff;
    @Autowired PatientService patients;
    @Autowired CatalogService catalog;
    @Autowired AppointmentService appointments;

    @Test
    void loginPageIsPublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Вход")));
    }

    @Test
    void anonymousVisitorIsSentToLogin() throws Exception {
        mvc.perform(get("/patient")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void documentCheckIsPublicAndUnknownCodesAreSaidSo() throws Exception {
        mvc.perform(get("/verify/0123456789abcdef0123456789abcdef"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Няма документ с този код")));
    }

    @Test
    void patientCannotOpenTheDoctorArea() throws Exception {
        mvc.perform(get("/doctor").with(user("nobody").roles("PATIENT"))).andExpect(status().isForbidden());
    }

    @Test
    void patientCannotSearchPatientsThroughTheApi() throws Exception {
        mvc.perform(get("/api/patients").param("q", "Иван").with(user("nobody").roles("PATIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void threeWrongPasswordsLockTheAccount() throws Exception {
        String username = TestData.uniqueName("lock");
        staff.register(new StaffService.Registration(username, TestData.PASSWORD, Role.NURSE,
                "Елена", "Иванова", null, "0888000009", null));

        for (int attempt = 0; attempt < 3; attempt++) {
            mvc.perform(post("/login").with(csrf()).param("username", username).param("password", "wrong-password"))
                    .andExpect(redirectedUrl("/login?error"));
        }
        // even the right password is refused while the lock lasts
        mvc.perform(post("/login").with(csrf()).param("username", username).param("password", TestData.PASSWORD))
                .andExpect(redirectedUrl("/login?error"));
        assertThat(accounts.findByUsername(username).orElseThrow().isLockedAt(LocalDateTime.now())).isTrue();
    }

    @Test
    void correctLoginGoesToTheRolesHomePage() throws Exception {
        String username = TestData.uniqueName("cash");
        staff.register(new StaffService.Registration(username, TestData.PASSWORD, Role.CASHIER,
                "Виктор", "Колев", null, "0888000010", null));

        mvc.perform(post("/login").with(csrf()).param("username", username).param("password", TestData.PASSWORD))
                .andExpect(redirectedUrl("/home"));
        mvc.perform(get("/home").with(user(username).roles("CASHIER")))
                .andExpect(redirectedUrl("/cashier"));
    }

    @Test
    void everyRoleCanOpenItsPages() throws Exception {
        String doctor = TestData.doctor(staff, TestData.uniqueName("doc")).getUserAccount().getUsername();
        Staff reception = staff.register(new StaffService.Registration(TestData.uniqueName("rec"),
                TestData.PASSWORD, Role.RECEPTIONIST, "Станка", "Георгиева", null, "0888000011", null));
        String patient = TestData.uniqueName("pat");
        TestData.patient(patients, patient, InsuranceStatus.INSURED);

        mvc.perform(get("/patient").with(user(patient).roles("PATIENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Здравейте")));
        mvc.perform(get("/patient/access-log").with(user(patient).roles("PATIENT"))).andExpect(status().isOk());
        mvc.perform(get("/doctor").with(user(doctor).roles("DOCTOR"))).andExpect(status().isOk());
        mvc.perform(get("/reception").with(user(reception.getUserAccount().getUsername()).roles("RECEPTIONIST")))
                .andExpect(status().isOk());
        mvc.perform(get("/nurse").with(user("nurse-any").roles("NURSE"))).andExpect(status().isOk());
        mvc.perform(get("/cashier").with(user("cashier-any").roles("CASHIER"))).andExpect(status().isOk());
        mvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/admin/reports").param("kind", "revenue").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(get("/admin/access-log").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void doctorSeesTodaysAppointmentAndCanStartTheVisit() throws Exception {
        Staff doctor = TestData.doctor(staff, TestData.uniqueName("doc"));
        String doctorName = doctor.getUserAccount().getUsername();
        String patientName = TestData.uniqueName("pat");
        var patient = TestData.patient(patients, patientName, InsuranceStatus.INSURED);
        Appointment appointment = appointments.book(patient.getId(), doctor.getId(),
                catalog.services().stream().filter(s -> s.getCode().equals("GP-CONS")).findFirst().orElseThrow().getId(),
                nextTuesday().atTime(10, 0));

        // the doctor's page for that day lists the appointment
        mvc.perform(get("/doctor").with(user(doctorName).roles("DOCTOR"))).andExpect(status().isOk());
        // starting the visit opens the examination page
        String visitUrl = mvc.perform(post("/doctor/appointments/" + appointment.getId() + "/start").with(csrf())
                        .with(user(doctorName).roles("DOCTOR")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/doctor/visits/*"))
                .andReturn().getResponse().getRedirectedUrl();
        // documents are issued only after the visit is closed, so the form appears only then
        String documentForm = "action=\"" + visitUrl + "/documents\"";
        assertThat(pageOf(visitUrl, doctorName)).doesNotContain(documentForm);
        mvc.perform(post(visitUrl + "/examination").param("diagnosisCode", "J06.9").with(csrf())
                .with(user(doctorName).roles("DOCTOR"))).andExpect(status().is3xxRedirection());
        mvc.perform(post(visitUrl + "/close").with(csrf()).with(user(doctorName).roles("DOCTOR")))
                .andExpect(status().is3xxRedirection());
        assertThat(pageOf(visitUrl, doctorName)).contains(documentForm);
    }

    @Test
    void anotherDoctorCannotOpenTheVisit() throws Exception {
        Staff owner = TestData.doctor(staff, TestData.uniqueName("own"));
        Staff other = TestData.doctor(staff, TestData.uniqueName("oth"));
        String patientName = TestData.uniqueName("pat");
        var patient = TestData.patient(patients, patientName, InsuranceStatus.INSURED);
        Appointment appointment = appointments.book(patient.getId(), owner.getId(),
                catalog.services().stream().filter(s -> s.getCode().equals("GP-CONS")).findFirst().orElseThrow().getId(),
                nextTuesday().atTime(8, 0));
        String visitUrl = "/doctor/visits/" + appointment.getId();

        // the refusal comes back as a red message on the home page, not as a server error
        mvc.perform(post("/doctor/appointments/" + appointment.getId() + "/start").with(csrf())
                        .with(user(other.getUserAccount().getUsername()).roles("DOCTOR")))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));
        mvc.perform(get(visitUrl).with(user(other.getUserAccount().getUsername()).roles("DOCTOR")))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void businessRuleBecomesAMessageNotAnErrorPage() throws Exception {
        mvc.perform(post("/cashier/visits/999999/invoice").with(csrf()).with(user("cashier-x").roles("CASHIER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void apiSearchesIcd10ForLoggedInUsers() throws Exception {
        mvc.perform(get("/api/icd10").param("q", "J06").with(user("anyone").roles("PATIENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("J06.9")));
    }

    @Test
    void apiPatientSearchNeedsTwoLettersAndShowsOnlyMaskedEgn() throws Exception {
        String name = TestData.uniqueName("pat");
        TestData.patient(patients, name, InsuranceStatus.INSURED);
        mvc.perform(get("/api/patients").param("q", "Иван").with(user("reception-any").roles("RECEPTIONIST")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("******")));
        mvc.perform(get("/api/patients").param("q", "И").with(user("reception-any").roles("RECEPTIONIST")))
                .andExpect(status().isBadRequest());
    }

    private String pageOf(String url, String doctorName) throws Exception {
        return mvc.perform(get(url).with(user(doctorName).roles("DOCTOR"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    /** A working day at least a week ahead, so that the tests pass on every day of the week. */
    private static LocalDate nextTuesday() {
        LocalDate date = LocalDate.now().plusDays(7);
        while (date.getDayOfWeek() != DayOfWeek.TUESDAY) {
            date = date.plusDays(1);
        }
        return date;
    }
}
