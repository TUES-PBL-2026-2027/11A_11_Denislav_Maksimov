package bg.elsys.clinic.web;

import bg.elsys.clinic.TestData;
import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.MedicalProfileService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.PrescriptionService;
import bg.elsys.clinic.service.StaffService;
import bg.elsys.clinic.service.VisitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The pages around the patient: finding them by ЕГН, their medical profile, the doctor's week, moving an
 * appointment, their prescriptions, and the own password of every user.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PatientCarePagesTest {

    @Autowired MockMvc mvc;
    @Autowired StaffService staff;
    @Autowired PatientService patients;
    @Autowired MedicalProfileService profiles;
    @Autowired CatalogService catalog;
    @Autowired AppointmentService appointments;
    @Autowired VisitService visits;
    @Autowired PrescriptionService prescriptions;

    private final LocalDate monday = LocalDate.now().plusDays(7).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
    private String egn;
    private String patientName;
    private Patient patient;
    private Staff doctor;
    private String doctorName;

    @BeforeEach
    void people() {
        egn = TestData.validEgn();
        patientName = TestData.uniqueName("pat");
        patient = patients.register(new PatientService.Registration(egn, "Калина", "Стоева", "0888123456",
                InsuranceStatus.INSURED, patientName, TestData.PASSWORD));
        doctorName = TestData.uniqueName("doc");
        doctor = TestData.doctor(staff, doctorName);
    }

    @Test
    void searchByEgnOpensTheFileForEveryStaffRole() throws Exception {
        as("RECEPTIONIST", "rec", post("/reception/search").param("q", egn))
                .andExpect(redirectedUrl("/reception/patients/" + patient.getId()));
        as("NURSE", "nur", post("/nurse/search").param("q", egn))
                .andExpect(redirectedUrl("/nurse/patients/" + patient.getId()));
        as("DOCTOR", doctorName, post("/doctor/search").param("q", egn))
                .andExpect(redirectedUrl("/doctor/patients/" + patient.getId()));
        as("ADMIN", "admin", post("/admin/access-log/search").param("q", egn))
                .andExpect(redirectedUrl("/admin/access-log?patientId=" + patient.getId()));
    }

    @Test
    void wrongEgnIsExplainedAndAMobileNumberIsNotTakenForAnEgn() throws Exception {
        String wrong = egn.substring(0, 9) + (egn.charAt(9) == '0' ? '1' : '0');
        as("RECEPTIONIST", "rec", post("/reception/search").param("q", wrong))
                .andExpect(flash().attributeExists("error"));
        as("RECEPTIONIST", "rec", post("/reception/search").param("q", "0888123456"))
                .andExpect(redirectedUrl("/reception?q=0888123456"));
    }

    @Test
    void nurseRecordsTheMedicalProfileAndTheDoctorSeesIt() throws Exception {
        String page = "/nurse/patients/" + patient.getId();
        as("NURSE", "nur", post(page + "/allergies").param("substance", "Пеницилин").param("severity", "HIGH"))
                .andExpect(flash().attributeExists("message"));
        as("NURSE", "nur", post(page + "/allergies").param("substance", "пеницилин").param("severity", "LOW"))
                .andExpect(flash().attributeExists("error"));
        as("NURSE", "nur", post(page + "/conditions").param("name", "Астма").param("sinceYear", "2015"))
                .andExpect(flash().attributeExists("message"));
        as("NURSE", "nur", post(page + "/blood-type").param("bloodType", "AB-"))
                .andExpect(flash().attributeExists("message"));
        as("NURSE", "nur", post(page + "/blood-type").param("bloodType", "C+"))
                .andExpect(flash().attributeExists("error"));

        assertThat(page("DOCTOR", doctorName, "/doctor/patients/" + patient.getId()))
                .contains("Пеницилин (тежка)", "Астма (от 2015 г.)")
                .containsPattern("value=\"AB-\"\\s+selected");
    }

    @Test
    void allergyAndConditionEnteredByMistakeAreRemovedButNotFromAnotherPatient() throws Exception {
        Long allergy = profiles.addAllergy(patient.getId(), "Аспирин", Severity.LOW).getId();
        Long condition = profiles.addChronicCondition(patient.getId(), "Диабет", null).getId();
        Patient other = TestData.patient(patients, TestData.uniqueName("oth"), InsuranceStatus.INSURED);
        String page = "/doctor/patients/" + patient.getId();
        assertThat(page("DOCTOR", doctorName, page)).contains(page + "/allergies/" + allergy + "/remove");

        as("NURSE", "nur", post("/nurse/patients/" + other.getId() + "/allergies/" + allergy + "/remove"))
                .andExpect(flash().attributeExists("error"));
        assertThat(profiles.allergiesOf(patient)).hasSize(1);

        as("DOCTOR", doctorName, post(page + "/allergies/" + allergy + "/remove"))
                .andExpect(redirectedUrl(page)).andExpect(flash().attributeExists("message"));
        as("NURSE", "nur", post("/nurse/patients/" + patient.getId() + "/conditions/" + condition + "/remove"))
                .andExpect(flash().attributeExists("message"));
        assertThat(profiles.allergiesOf(patient)).isEmpty();
        assertThat(profiles.conditionsOf(patient)).isEmpty();
        assertThat(page("ADMIN", "admin", "/admin/access-log?patientId=" + patient.getId())).contains("премахване");
    }

    @Test
    void receptionChangesInsuranceAndPersonalDoctor() throws Exception {
        as("RECEPTIONIST", "rec", post("/reception/patients/" + patient.getId() + "/insurance")
                .param("insuranceStatus", "UNINSURED").param("personalDoctorId", doctor.getId().toString()))
                .andExpect(flash().attributeExists("message"));

        assertThat(page("PATIENT", patientName, "/patient")).contains("неосигурен", "личен лекар: д-р Мария Петрова");
    }

    @Test
    void weekShowsTheAppointmentAndItsDayOffersTheVisit() throws Exception {
        book(9);

        assertThat(page("DOCTOR", doctorName, "/doctor/week?date=" + monday.plusDays(3)))
                .contains("Калина Стоева", "Почивен ден");
        assertThat(page("DOCTOR", doctorName, "/doctor?date=" + monday)).contains("Започни преглед");
    }

    @Test
    void patientMovesTheirAppointmentButNotSomeoneElses() throws Exception {
        Appointment appointment = book(9);
        String url = "/patient/appointments/" + appointment.getId() + "/reschedule";
        String stranger = TestData.uniqueName("oth");
        TestData.patient(patients, stranger, InsuranceStatus.INSURED);

        as("PATIENT", stranger, post(url).param("startsAt", monday.atTime(11, 0).toString()))
                .andExpect(flash().attributeExists("error"));
        assertThat(page("PATIENT", patientName, url)).contains("Сегашен час");
        as("PATIENT", patientName, post(url).param("startsAt", monday.atTime(11, 0).toString()))
                .andExpect(redirectedUrl("/patient")).andExpect(flash().attributeExists("message"));

        assertThat(appointments.get(appointment.getId()).getStartsAt()).isEqualTo(monday.atTime(11, 0));
    }

    @Test
    void patientDownloadsTheirPrescriptionButNotSomeoneElses() throws Exception {
        var visit = visits.start(book(9).getId(), doctorName);
        var prescription = prescriptions.issue(visit.getId(), doctorName, List.of(new PrescriptionService.ItemRequest(
                catalog.medicines().get(0).getId(), "1 таблетка", 1, 5))).prescription();
        String url = "/patient/prescriptions/" + prescription.getId() + "/pdf";
        String stranger = TestData.uniqueName("oth");
        TestData.patient(patients, stranger, InsuranceStatus.INSURED);

        assertThat(page("PATIENT", patientName, "/patient")).contains(prescription.getNumber());
        assertThat(page("PATIENT", patientName, url)).startsWith("%PDF");
        mvc.perform(get(url).with(user(stranger).roles("PATIENT"))).andExpect(status().is3xxRedirection());
    }

    @Test
    void doseWithACommaStaysWholeWhenThereIsOneMedicine() throws Exception {
        var visit = visits.start(book(9).getId(), doctorName);

        as("DOCTOR", doctorName, post("/doctor/visits/" + visit.getId() + "/prescriptions")
                .param("medicineId", catalog.medicines().get(0).getId().toString()).param("dose", "1,5 таблетки")
                .param("timesPerDay", "2").param("durationDays", "5")).andExpect(flash().attributeExists("message"));

        assertThat(prescriptions.forVisit(visit).get(0).getItems()).singleElement()
                .satisfies(item -> assertThat(item.getDose()).isEqualTo("1,5 таблетки"));
    }

    @Test
    void medicineRowsWithoutAMedicineAreSkipped() throws Exception {
        var visit = visits.start(book(9).getId(), doctorName);
        String medicine = catalog.medicines().get(0).getId().toString();

        as("DOCTOR", doctorName, post("/doctor/visits/" + visit.getId() + "/prescriptions")
                .param("medicineId", "", medicine, "").param("dose", "", "1 таблетка", "")
                .param("timesPerDay", "", "3", "").param("durationDays", "", "7", ""))
                .andExpect(flash().attributeExists("message"));
        as("DOCTOR", doctorName, post("/doctor/visits/" + visit.getId() + "/prescriptions").param("medicineId", ""))
                .andExpect(flash().attribute("error", containsString("поне едно лекарство")));

        assertThat(prescriptions.forVisit(visit)).singleElement()
                .satisfies(issued -> assertThat(issued.getItems().get(0).getTimesPerDay()).isEqualTo(3));
    }

    @Test
    void passwordIsChangedOnlyWithTheCurrentOneAndTwoEqualNewOnes() throws Exception {
        changePassword("wrong-password", "new-password-1", "new-password-1")
                .andExpect(flash().attribute("error", containsString("грешна")));
        changePassword(TestData.PASSWORD, "new-password-1", "new-password-2")
                .andExpect(flash().attribute("error", containsString("не съвпадат")));
        changePassword(TestData.PASSWORD, "new-password-1", "new-password-1")
                .andExpect(flash().attributeExists("message"));

        signIn(patientName, TestData.PASSWORD).andExpect(redirectedUrl("/login?error"));
        signIn(patientName, "new-password-1").andExpect(redirectedUrl("/home"));
        assertThat(page("PATIENT", patientName, "/account")).contains(patientName);
    }

    @Test
    void administratorSetsANewPasswordWhichUnlocksTheAccountAndEndsItsSessions() throws Exception {
        MockHttpSession session = (MockHttpSession) signIn(patientName, TestData.PASSWORD).andReturn()
                .getRequest().getSession();
        for (int i = 0; i < 3; i++) {
            signIn(patientName, "wrong-password");
        }
        signIn(patientName, TestData.PASSWORD).andExpect(redirectedUrl("/login?error"));

        reset("ADMIN", "admin", patientName, "short").andExpect(flash().attributeExists("error"));
        reset("ADMIN", "admin", "no.such.user", "new-password-1").andExpect(flash().attributeExists("error"));
        reset("ADMIN", patientName, patientName, "new-password-1")
                .andExpect(flash().attribute("error", containsString("Моят профил")));
        reset("ADMIN", "admin", patientName, "new-password-1").andExpect(flash().attributeExists("message"));

        mvc.perform(get("/patient").session(session)).andExpect(redirectedUrl("/login?expired"));
        signIn(patientName, "new-password-1").andExpect(redirectedUrl("/home"));
        mvc.perform(post("/admin/password").with(csrf()).with(user(doctorName).roles("DOCTOR"))
                .param("username", patientName).param("password", "new-password-2")).andExpect(status().isForbidden());
    }

    @Test
    void deactivatedEmployeeIsSignedOutAtOnce() throws Exception {
        String name = TestData.uniqueName("cash");
        Staff cashier = staff.register(new StaffService.Registration(name, TestData.PASSWORD, Role.CASHIER,
                "Виктор", "Колев", null, "0888000013", null));
        MockHttpSession session = (MockHttpSession) signIn(name, TestData.PASSWORD).andReturn()
                .getRequest().getSession();
        mvc.perform(get("/cashier").session(session)).andExpect(status().isOk());

        staff.setActive(cashier.getId(), false);

        mvc.perform(get("/cashier").session(session)).andExpect(redirectedUrl("/login?expired"));
    }

    @Test
    void refusedRegistrationKeepsWhatWasTypedButNotThePassword() throws Exception {
        var typed = as("RECEPTIONIST", "rec", post("/reception/patients").param("egn", egn).param("firstName", "Ана")
                .param("lastName", "Илиева").param("phone", "0888").param("insuranceStatus", "INSURED")
                .param("username", TestData.uniqueName("new")).param("password", TestData.PASSWORD))
                .andExpect(flash().attribute("error", containsString("вече е регистриран")))
                .andReturn().getFlashMap();

        String page = mvc.perform(get("/reception").flashAttrs(typed).with(user("rec").roles("RECEPTIONIST")))
                .andReturn().getResponse().getContentAsString();
        assertThat(page).contains("value=\"Илиева\"").doesNotContain(TestData.PASSWORD);
    }

    private Appointment book(int hour) {
        Long service = catalog.services().stream().filter(s -> s.getCode().equals("GP-CONS")).findFirst()
                .orElseThrow().getId();
        return appointments.book(patient.getId(), doctor.getId(), service, monday.atTime(hour, 0));
    }

    private ResultActions changePassword(String current, String wanted, String repeated) throws Exception {
        return as("PATIENT", patientName, post("/account/password").param("currentPassword", current)
                .param("newPassword", wanted).param("repeatedPassword", repeated));
    }

    private ResultActions reset(String role, String actor, String username, String password) throws Exception {
        return as(role, actor, post("/admin/password").param("username", username).param("password", password));
    }

    private ResultActions signIn(String username, String password) throws Exception {
        return mvc.perform(post("/login").with(csrf()).param("username", username).param("password", password));
    }

    private ResultActions as(String role, String username, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(csrf()).with(user(username).roles(role)))
                .andExpect(status().is3xxRedirection());
    }

    private String page(String role, String username, String url) throws Exception {
        return mvc.perform(get(url).with(user(username).roles(role))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }
}
