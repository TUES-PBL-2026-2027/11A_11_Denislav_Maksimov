package bg.elsys.clinic.web;

import bg.elsys.clinic.TestData;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.MedicalService;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.StaffService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;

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
 * The mistakes an administrator can make in the forms: prices that start later or are mistyped, codes that
 * are already used, texts that are too long. Each one must end with a message, never with an error page.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminPagesTest {

    @Autowired MockMvc mvc;
    @Autowired StaffService staff;
    @Autowired PatientService patients;
    @Autowired CatalogService catalog;

    private final LocalDate today = LocalDate.now();

    @Test
    void deactivatedEmployeeCannotSignInUntilActivatedAgain() throws Exception {
        String username = TestData.uniqueName("left");
        Staff employee = staff.register(new StaffService.Registration(username, TestData.PASSWORD, Role.CASHIER,
                "Виктор", "Колев", null, "0888000012", null));

        asAdmin(post("/admin/staff/" + employee.getId() + "/active").param("active", "false"))
                .andExpect(flash().attributeExists("message"));
        signIn(username).andExpect(redirectedUrl("/login?error"));

        asAdmin(post("/admin/staff/" + employee.getId() + "/active").param("active", "true"))
                .andExpect(flash().attributeExists("message"));
        signIn(username).andExpect(redirectedUrl("/home"));
    }

    @Test
    void serviceWhosePriceStartsLaterDoesNotBreakTheAdminPage() throws Exception {
        String code = TestData.uniqueName("svc");
        addService(code, "30,00", today.plusMonths(1)).andExpect(flash().attributeExists("message"));

        assertThat(rowOf(code)).contains("още няма");
    }

    @Test
    void priceWithCommaIsSaved() throws Exception {
        String code = TestData.uniqueName("svc");
        addService(code, "45,50", today).andExpect(flash().attributeExists("message"));

        assertThat(service(code).priceOn(today)).isEqualTo(Money.ofEuros("45,50"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.234,50", "10,999", "-5", "100000,01", "без пари", " "})
    void wrongPriceIsRefusedAndTheOldOneStays(String price) throws Exception {
        MedicalService service = serviceWithPrice("40,00");

        addPrice(service, price, today).andExpect(flash().attributeExists("error"));

        assertThat(service(service.getCode()).priceOn(today)).isEqualTo(Money.ofEuros("40,00"));
    }

    @Test
    void secondPriceForTheSameDayCorrectsTheFirst() throws Exception {
        MedicalService service = serviceWithPrice("40,00");

        addPrice(service, "35,00", today).andExpect(flash().attributeExists("message"));

        assertThat(service(service.getCode()).priceOn(today)).isEqualTo(Money.ofEuros("35,00"));
    }

    @Test
    void usedServiceCodeBecomesAMessage() throws Exception {
        MedicalService service = serviceWithPrice("40,00");

        addService(service.getCode(), "10,00", today)
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", containsString("вече има такъв")));
    }

    @Test
    void tooLongServiceCodeBecomesAMessage() throws Exception {
        addService("X".repeat(21), "10,00", today)
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", containsString("твърде дълга")));
    }

    @Test
    void tooLongPhoneOfAPatientBecomesAMessage() throws Exception {
        String username = TestData.uniqueName("pat");
        TestData.patient(patients, username, InsuranceStatus.INSURED);

        mvc.perform(post("/patient/profile").param("phone", "0".repeat(21)).with(csrf())
                        .with(user(username).roles("PATIENT")))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", containsString("Телефонът")));
    }

    @Test
    void packageWithoutServicesBecomesAMessage() throws Exception {
        asAdmin(post("/admin/packages").param("code", TestData.uniqueName("pkg")).param("name", "Празен пакет"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void rolesAndDaysAreInBulgarian() throws Exception {
        TestData.doctor(staff, TestData.uniqueName("doc"));

        assertThat(adminPage()).contains(">" + Role.DOCTOR.label() + "<", ">понеделник<")
                .doesNotContain(">DOCTOR<", ">MONDAY<");
    }

    private ResultActions signIn(String username) throws Exception {
        return mvc.perform(post("/login").with(csrf()).param("username", username)
                .param("password", TestData.PASSWORD));
    }

    private ResultActions asAdmin(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(csrf()).with(user("admin").roles("ADMIN")));
    }

    private ResultActions addService(String code, String price, LocalDate validFrom) throws Exception {
        return asAdmin(post("/admin/services").param("code", code).param("name", "Услуга " + code)
                .param("durationMin", "20").param("nhifCoveragePct", "0")
                .param("price", price).param("validFrom", validFrom.toString()));
    }

    private ResultActions addPrice(MedicalService service, String price, LocalDate validFrom) throws Exception {
        return asAdmin(post("/admin/services/" + service.getId() + "/prices")
                .param("price", price).param("validFrom", validFrom.toString()));
    }

    private MedicalService serviceWithPrice(String price) {
        String code = TestData.uniqueName("svc");
        return catalog.addService(code, "Услуга " + code, 20, 0, Money.ofEuros(price), today);
    }

    private MedicalService service(String code) {
        return catalog.services().stream().filter(s -> s.getCode().equals(code)).findFirst().orElseThrow();
    }

    private String adminPage() throws Exception {
        return mvc.perform(get("/admin").with(user("admin").roles("ADMIN"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    /** The table row of one service on the administrator's page. */
    private String rowOf(String code) throws Exception {
        String page = adminPage();
        int start = page.indexOf("<td>" + code + "</td>");
        assertThat(start).as("row of %s", code).isNotNegative();
        return page.substring(start, page.indexOf("</tr>", start));
    }
}
