package bg.elsys.clinic.service;

import bg.elsys.clinic.SampleVisits;
import bg.elsys.clinic.domain.Egn;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.repository.PatientRepository;
import bg.elsys.clinic.repository.StaffRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class PatientRegistrationTest {

    @Test
    void personWhoIsNotBornYetIsRefusedBeforeAnythingIsSaved() {
        PatientRepository patients = mock(PatientRepository.class);
        AccountService accounts = mock(AccountService.class);
        PatientService service = new PatientService(patients, mock(StaffRepository.class), accounts,
                mock(PersonalNumberVault.class), mock(AuditService.class), SampleVisits.clockAt(SampleVisits.START));
        String bornIn2050 = "504101000" + Egn.controlDigit("5041010000");

        assertThatThrownBy(() -> service.register(new PatientService.Registration(bornIn2050, "Иван", "Димитров",
                "0888", InsuranceStatus.INSURED, "ivan", "long-password")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("бъдещето");
        verifyNoInteractions(patients, accounts);
    }
}
