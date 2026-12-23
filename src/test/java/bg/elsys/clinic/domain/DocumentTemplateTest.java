package bg.elsys.clinic.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The document template: every document prints the same header, then its own body lines.
 */
class DocumentTemplateTest {

    private static final String CODE = "0123456789abcdef0123456789abcdef";
    private static final LocalDateTime ISSUED = LocalDateTime.of(2026, 12, 3, 10, 0);

    private final Visit visit = visitWithDoctorAndPatient();

    @Test
    void everyDocumentStartsWithTheSameHeader() {
        MedicalDocument sick = DocumentFactory.create(DocumentType.SICK_LEAVE, visit,
                new DocumentDraft("грип", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5)),
                "SL-2026-000001", CODE, ISSUED);
        MedicalDocument referral = DocumentFactory.create(DocumentType.REFERRAL, visit,
                new DocumentDraft("към кардиолог", null, null), "REF-2026-000002", CODE, ISSUED);

        assertThat(sick.contentLines().get(0)).isEqualTo("Клиника");
        assertThat(sick.contentLines().get(1)).isEqualTo("Номер: SL-2026-000001");
        assertThat(referral.contentLines().get(1)).isEqualTo("Номер: REF-2026-000002");
        assertThat(referral.title()).isEqualTo("Направление");
    }

    @Test
    void sickLeaveCountsBothEndDays() {
        SickLeave leave = (SickLeave) DocumentFactory.create(DocumentType.SICK_LEAVE, visit,
                new DocumentDraft(null, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5)),
                "SL-1", CODE, ISSUED);
        assertThat(leave.days()).isEqualTo(3);
    }

    @Test
    void periodDocumentsAreValidOnlyInsideThePeriod() {
        MedicalCertificate certificate = (MedicalCertificate) DocumentFactory.create(DocumentType.MEDICAL_CERTIFICATE,
                visit, new DocumentDraft("работа", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 10)),
                "CERT-1", CODE, ISSUED);
        assertThat(certificate.isValidOn(LocalDate.of(2026, 12, 3))).isTrue();
        assertThat(certificate.isValidOn(LocalDate.of(2026, 12, 11))).isFalse();
    }

    @Test
    void referralHasNoValidityPeriod() {
        MedicalDocument referral = DocumentFactory.create(DocumentType.REFERRAL, visit,
                new DocumentDraft("x", null, null), "REF-1", CODE, ISSUED);
        assertThat(referral).isNotInstanceOf(HasValidityPeriod.class);
        assertThat(DocumentType.REFERRAL.hasValidityPeriod()).isFalse();
    }

    @Test
    void sickLeaveWithoutPeriodIsRefused() {
        assertThatThrownBy(() -> DocumentFactory.create(DocumentType.SICK_LEAVE, visit,
                new DocumentDraft(null, null, null), "SL-2", CODE, ISSUED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("дата");
    }

    @Test
    void diagnosisIsNotPrintedOnTheDocument() {
        MedicalDocument sick = DocumentFactory.create(DocumentType.SICK_LEAVE, visit,
                new DocumentDraft("грип", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5)),
                "SL-3", CODE, ISSUED);
        List<String> lines = sick.contentLines();
        assertThat(String.join("\n", lines)).doesNotContain("J06.9");
    }

    private static Visit visitWithDoctorAndPatient() {
        UserAccount doctorAccount = new UserAccount("doctor-test", "hash", Role.DOCTOR);
        Staff doctor = new Staff(doctorAccount, "Мария", "Петрова", "Общопрактикуващ", "0888", null);
        Patient patient = new Patient("enc", "hmac", "Иван", "Димитров", "0888111", InsuranceStatus.INSURED);
        MedicalService service = new MedicalService("GP-TEST", "Консултация", 20, 60);
        Appointment appointment = Appointment.book(patient, doctor, service, LocalDateTime.of(2026, 12, 3, 9, 0));
        appointment.confirm();
        Visit visit = new Visit(appointment);
        visit.updateExamination("кашлица", new Icd10Code("J06.9", "Остра инфекция"), "почивка", null);
        return visit;
    }
}
