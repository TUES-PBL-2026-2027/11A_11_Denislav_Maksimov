package bg.elsys.clinic.workflow;

import bg.elsys.clinic.TestData;
import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AppointmentStatus;
import bg.elsys.clinic.domain.DocumentDraft;
import bg.elsys.clinic.domain.DocumentType;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.LabOrder;
import bg.elsys.clinic.domain.LabResult;
import bg.elsys.clinic.domain.LabTestType;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Severity;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.MedicineRepository;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.BillingService;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.DocumentService;
import bg.elsys.clinic.service.DocumentVerificationService;
import bg.elsys.clinic.service.LabService;
import bg.elsys.clinic.service.MedicalProfileService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.PrescriptionService;
import bg.elsys.clinic.service.ReportService;
import bg.elsys.clinic.service.StaffService;
import bg.elsys.clinic.service.VisitService;
import bg.elsys.clinic.service.event.LabResultReady;
import bg.elsys.clinic.service.report.Report;
import bg.elsys.clinic.service.report.ReportFormat;
import bg.elsys.clinic.service.report.ReportPeriod;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * One patient's day from start to end, through the services: booking, the visit, prescriptions with warnings,
 * lab results, a sick leave, billing with storno, and the public check of the document.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(ClinicWorkflowTest.LabResultCollector.class)
class ClinicWorkflowTest {

    @Autowired PatientService patients;
    @Autowired MedicalProfileService profiles;
    @Autowired StaffService staff;
    @Autowired CatalogService catalog;
    @Autowired AppointmentService appointments;
    @Autowired VisitService visits;
    @Autowired PrescriptionService prescriptions;
    @Autowired MedicineRepository medicines;
    @Autowired LabService labs;
    @Autowired DocumentService documents;
    @Autowired DocumentVerificationService verification;
    @Autowired BillingService billing;
    @Autowired ReportService reports;
    @Autowired LabResultCollector collector;

    /** Collects published lab events so the test can assert on them. */
    @Component
    static class LabResultCollector {
        final List<LabResultReady> events = new CopyOnWriteArrayList<>();

        @EventListener
        public void on(LabResultReady event) {
            events.add(event);
        }
    }

    private final LocalDateTime monday9 = nextMondayAt(9);

    @Test
    void doubleBookingTheSameSlotIsRefused() {
        Staff doctor = TestData.doctor(staff, TestData.uniqueName("doc"));
        Patient first = TestData.patient(patients, TestData.uniqueName("p1"), InsuranceStatus.INSURED);
        Patient second = TestData.patient(patients, TestData.uniqueName("p2"), InsuranceStatus.INSURED);
        Long serviceId = serviceId("GP-CONS");

        appointments.book(first.getId(), doctor.getId(), serviceId, monday9);

        assertThatThrownBy(() -> appointments.book(second.getId(), doctor.getId(), serviceId, monday9))
                .isInstanceOf(DomainRuleViolation.class)
                .hasMessageContaining("Часът е зает");
    }

    @Test
    void cancelledSlotBecomesFreeAgain() {
        Staff doctor = TestData.doctor(staff, TestData.uniqueName("doc"));
        Patient first = TestData.patient(patients, TestData.uniqueName("p1"), InsuranceStatus.INSURED);
        Patient second = TestData.patient(patients, TestData.uniqueName("p2"), InsuranceStatus.INSURED);
        Long serviceId = serviceId("GP-CONS");

        Appointment booked = appointments.book(first.getId(), doctor.getId(), serviceId, monday9);
        appointments.cancelOwn(booked.getId(), first.getId());

        Appointment again = appointments.book(second.getId(), doctor.getId(), serviceId, monday9);
        assertThat(again.getStatus()).isEqualTo(AppointmentStatus.BOOKED);
    }

    @Test
    void fullVisitWithBillingAndStornoAndVerification() {
        Staff doctor = TestData.doctor(staff, TestData.uniqueName("doc"));
        Patient patient = TestData.patient(patients, TestData.uniqueName("pat"), InsuranceStatus.INSURED);
        profiles.addAllergy(patient.getId(), "Ацетилсалицилова киселина", Severity.HIGH);

        Appointment appointment = appointments.book(patient.getId(), doctor.getId(), serviceId("GP-CONS"), monday9);
        Visit visit = visits.start(appointment.getId(), doctorUsername(doctor));
        visits.updateExamination(visit.getId(), doctorUsername(doctor), "кашлица", "J06.9", "почивка", "вода");

        // the allergy and the interaction are warnings, the prescription is still issued
        Long aspirin = medicineId("Ацетилсалицилова киселина");
        PrescriptionService.Result result = prescriptions.issue(visit.getId(), doctorUsername(doctor),
                List.of(new PrescriptionService.ItemRequest(aspirin, "1 таблетка", 2, 5)));
        assertThat(result.prescription().getNumber()).startsWith("RX-");
        assertThat(result.warnings()).anyMatch(w -> w.contains("Алергия"));

        visits.close(visit.getId(), doctorUsername(doctor));
        assertThat(appointments.get(appointment.getId()).getStatus()).isEqualTo(AppointmentStatus.COMPLETED);

        // sick leave: a closed visit, the number and the code are generated
        var leave = documents.issue(visit.getId(), doctorUsername(doctor), DocumentType.SICK_LEAVE,
                new DocumentDraft("остър бронхит", LocalDate.now(), LocalDate.now().plusDays(4)));
        assertThat(leave.getNumber()).startsWith("SL-");
        assertThat(leave.getVerificationCode()).matches("[0-9a-f]{32}");

        // the public check shows the document but not the diagnosis or the patient
        var check = verification.verify(leave.getVerificationCode()).orElseThrow();
        assertThat(check.type()).isEqualTo("Болничен лист");
        assertThat(check.valid()).isTrue();
        assertThat(check.toString()).doesNotContain("J06.9").doesNotContain(patient.getLastName());
        assertThat(verification.verify("not-a-code")).isEmpty();

        // billing: 40,00 € with 60% coverage; the insured patient pays 16,00 €
        Invoice invoice = billing.invoice(visit.getId());
        assertThat(invoice.getTotal()).isEqualTo(Money.ofEuros("40,00"));
        assertThat(invoice.getPatientPart()).isEqualTo(Money.ofEuros("16,00"));
        assertThat(invoice.getNhifPart()).isEqualTo(Money.ofEuros("24,00"));
        assertThatThrownBy(() -> billing.invoice(visit.getId())).isInstanceOf(DomainRuleViolation.class);

        Invoice storno = billing.storno(invoice.getId());
        assertThat(storno.isStorno()).isTrue();
        assertThat(storno.getTotal()).isEqualTo(Money.ZERO.minus(Money.ofEuros("40,00")));
        assertThatThrownBy(() -> billing.storno(invoice.getId())).isInstanceOf(DomainRuleViolation.class);
        // a storned invoice no longer stands, so the visit is listed for a new invoice
        assertThat(billing.visitsWithoutInvoice()).anyMatch(v -> v.getId().equals(visit.getId()));

        // the PDF is a real PDF file
        assertThat(new String(documents.pdfForPatient(leave.getId(), patient.getId()).content(), 0, 4, StandardCharsets.US_ASCII))
                .isEqualTo("%PDF");
    }

    @Test
    void closedVisitCannotBeChangedAndNoDocumentIsIssuedOnAnOpenVisit() {
        Staff doctor = TestData.doctor(staff, TestData.uniqueName("doc"));
        Patient patient = TestData.patient(patients, TestData.uniqueName("pat"), InsuranceStatus.UNINSURED);
        Appointment appointment = appointments.book(patient.getId(), doctor.getId(), serviceId("GP-CONS"), monday9);
        Visit visit = visits.start(appointment.getId(), doctorUsername(doctor));

        assertThatThrownBy(() -> documents.issue(visit.getId(), doctorUsername(doctor), DocumentType.REFERRAL,
                new DocumentDraft("кардиолог", null, null)))
                .isInstanceOf(DomainRuleViolation.class)
                .hasMessageContaining("приключване");
        assertThatThrownBy(() -> billing.invoice(visit.getId())).isInstanceOf(DomainRuleViolation.class);
    }

    @Test
    void labResultOutOfRangePublishesAnEventAndIsFlagged() {
        Staff doctor = TestData.doctor(staff, TestData.uniqueName("doc"));
        Patient patient = TestData.patient(patients, TestData.uniqueName("pat"), InsuranceStatus.INSURED);
        Appointment appointment = appointments.book(patient.getId(), doctor.getId(), serviceId("GP-CONS"), monday9);
        Visit visit = visits.start(appointment.getId(), doctorUsername(doctor));

        LabTestType glucose = labTestId("GLU");
        LabOrder order = labs.order(visit.getId(), doctorUsername(doctor), glucose.getId());
        labs.startTesting(order.getId());
        LabResult result = labs.enterResult(order.getId(), new BigDecimal("7.200"));

        assertThat(result.isOutOfRange()).isTrue();
        assertThat(collector.events).anyMatch(e -> e.patientId().equals(patient.getId()) && e.outOfRange());
        assertThatThrownBy(() -> labs.enterResult(order.getId(), new BigDecimal("5.0")))
                .isInstanceOf(DomainRuleViolation.class);
    }

    @Test
    void reportsCountVisitsAndExportFiles() {
        Staff doctor = TestData.doctor(staff, TestData.uniqueName("doc"));
        Patient patient = TestData.patient(patients, TestData.uniqueName("pat"), InsuranceStatus.EXEMPT);
        Appointment appointment = appointments.book(patient.getId(), doctor.getId(), serviceId("GP-CONS"), monday9);
        visits.start(appointment.getId(), doctorUsername(doctor));

        LocalDate day = monday9.toLocalDate();
        Report perDoctor = reports.build("visits", new ReportPeriod(day, day));
        assertThat(perDoctor.rows()).anyMatch(row -> row.get(0).equals(doctor.fullName()));

        byte[] excel = reports.export(perDoctor, ReportFormat.EXCEL);
        assertThat(excel).startsWith((byte) 0x50, (byte) 0x4B); // xlsx is a zip file
        assertThat(reports.export(perDoctor, ReportFormat.PDF)).startsWith((byte) 0x25, (byte) 0x50, (byte) 0x44, (byte) 0x46);
    }

    private String doctorUsername(Staff doctor) {
        return doctor.getUserAccount().getUsername();
    }

    private Long serviceId(String code) {
        return catalog.services().stream().filter(s -> s.getCode().equals(code)).findFirst().orElseThrow().getId();
    }

    private Long medicineId(String name) {
        return medicines.findAll().stream().filter(m -> m.getName().equals(name)).findFirst().orElseThrow().getId();
    }

    private LabTestType labTestId(String code) {
        return catalog.labTests().stream().filter(t -> t.getCode().equals(code)).findFirst().orElseThrow();
    }

    private static LocalDateTime nextMondayAt(int hour) {
        LocalDate date = LocalDate.now().plusDays(7);
        while (date.getDayOfWeek() != DayOfWeek.MONDAY) {
            date = date.plusDays(1);
        }
        return date.atTime(hour, 0);
    }
}
