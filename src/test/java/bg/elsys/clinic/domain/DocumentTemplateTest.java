package bg.elsys.clinic.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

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
        MedicalDocument sick = DocumentType.SICK_LEAVE.create(header("SL-2026-000001"),
                new DocumentDraft("грип", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5)));
        MedicalDocument referral = DocumentType.REFERRAL.create(header("REF-2026-000002"),
                new DocumentDraft("към кардиолог", null, null));

        assertThat(sick.contentLines().get(0)).isEqualTo("Клиника");
        assertThat(sick.contentLines().get(1)).isEqualTo("Номер: SL-2026-000001");
        assertThat(referral.contentLines().get(1)).isEqualTo("Номер: REF-2026-000002");
        assertThat(referral.title()).isEqualTo("Направление");
    }

    @Test
    void sickLeaveCountsBothEndDays() {
        SickLeave leave = (SickLeave) DocumentType.SICK_LEAVE.create(header("SL-1"),
                new DocumentDraft(null, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5)));
        assertThat(leave.days()).isEqualTo(3);
    }

    @Test
    void periodDocumentsAreValidOnlyInsideThePeriod() {
        MedicalCertificate certificate = (MedicalCertificate) DocumentType.MEDICAL_CERTIFICATE.create(header("CERT-1"),
                new DocumentDraft("работа", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 10)));
        assertThat(certificate.isValidOn(LocalDate.of(2026, 12, 3))).isTrue();
        assertThat(certificate.isValidOn(LocalDate.of(2026, 12, 11))).isFalse();
    }

    @Test
    void referralHasNoValidityPeriod() {
        MedicalDocument referral = DocumentType.REFERRAL.create(header("REF-1"),
                new DocumentDraft("x", null, null));
        assertThat(referral).isNotInstanceOf(HasValidityPeriod.class);
    }

    @Test
    void sickLeaveWithoutPeriodIsRefused() {
        assertThatThrownBy(() -> DocumentType.SICK_LEAVE.create(header("SL-2"),
                new DocumentDraft(null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("дата");
    }

    @Test
    void diagnosisIsNotPrintedOnTheDocument() {
        MedicalDocument sick = DocumentType.SICK_LEAVE.create(header("SL-3"),
                new DocumentDraft("грип", LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 5)));
        List<String> lines = sick.contentLines();
        assertThat(String.join("\n", lines)).doesNotContain("J06.9");
    }

    @ParameterizedTest
    @EnumSource(DocumentType.class)
    void everyKindCreatesItsOwnDocument(DocumentType type) {
        LocalDate day = LocalDate.of(2026, 12, 3);

        MedicalDocument document = type.create(header("N-1"), new DocumentDraft("подробности", day, day));

        assertThat(document.type()).isEqualTo(type);
        assertThat(document.title()).isEqualTo(type.label());
    }

    @Test
    void periodThatEndsBeforeItStartsIsRefused() {
        DocumentDraft draft = new DocumentDraft(null, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 3));

        assertThatThrownBy(() -> DocumentType.SCHOOL_NOTE.create(header("SCH-1"), draft))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sickLeaveCanBeAtMostAYear() {
        LocalDate first = LocalDate.of(2026, 1, 1);

        assertThat(DocumentType.SICK_LEAVE.create(header("SL-4"), new DocumentDraft(null, first, first.plusDays(364))))
                .isNotNull();
        assertThatThrownBy(() -> DocumentType.SICK_LEAVE.create(header("SL-5"),
                new DocumentDraft(null, first, first.plusDays(365)))).isInstanceOf(IllegalArgumentException.class);
    }

    private DocumentHeader header(String number) {
        return new DocumentHeader(visit, number, CODE, ISSUED);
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
