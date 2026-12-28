package bg.elsys.clinic.workflow;

import bg.elsys.clinic.TestData;
import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.InsuranceStatus;
import bg.elsys.clinic.domain.Invoice;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.domain.Notification;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.AppointmentRepository;
import bg.elsys.clinic.repository.MedicineRepository;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.BillingService;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.LabService;
import bg.elsys.clinic.service.NotificationService;
import bg.elsys.clinic.service.Notifier;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.PrescriptionService;
import bg.elsys.clinic.service.ReminderService;
import bg.elsys.clinic.service.ReportService;
import bg.elsys.clinic.service.StaffService;
import bg.elsys.clinic.service.VisitService;
import bg.elsys.clinic.service.WaitlistService;
import bg.elsys.clinic.service.report.ReportPeriod;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * What happens to an appointment after it is booked: moving, cancelling, the waiting list and the reminders,
 * and the messages the patient gets. Also the booking of a package as one appointment.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AppointmentChangesTest {

    @Autowired PatientService patients;
    @Autowired StaffService staff;
    @Autowired CatalogService catalog;
    @Autowired AppointmentService appointments;
    @Autowired AppointmentRepository appointmentRepository;
    @Autowired WaitlistService waitlist;
    @Autowired NotificationService notifications;
    @Autowired Notifier notifier;
    @Autowired VisitService visits;
    @Autowired BillingService billing;
    @Autowired LabService labs;
    @Autowired PrescriptionService prescriptions;
    @Autowired MedicineRepository medicines;
    @Autowired ReportService reports;

    private final LocalDate monday = LocalDate.now().plusDays(7).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
    private Staff doctor;
    private Patient patient;
    private Patient other;

    @BeforeEach
    void people() {
        doctor = TestData.doctor(staff, TestData.uniqueName("doc"));
        patient = TestData.patient(patients, TestData.uniqueName("pat"), InsuranceStatus.INSURED);
        other = TestData.patient(patients, TestData.uniqueName("oth"), InsuranceStatus.INSURED);
    }

    @Test
    void movedAppointmentFreesTheOldTimeAndTakesTheNewOne() {
        Appointment appointment = book(patient, 9);

        appointments.rescheduleOwn(appointment.getId(), patient.getId(), monday.atTime(11, 0));

        assertThat(appointments.get(appointment.getId()).getStartsAt()).isEqualTo(monday.atTime(11, 0));
        assertThat(book(other, 9).getId()).isNotNull();
        assertThatThrownBy(() -> book(other, 11)).isInstanceOf(DomainRuleViolation.class);
    }

    @Test
    void appointmentCannotBeMovedOnTopOfAnotherOne() {
        book(other, 10);
        Appointment appointment = book(patient, 9);

        assertThatThrownBy(() -> appointments.rescheduleOwn(appointment.getId(), patient.getId(),
                monday.atTime(10, 10)))
                .isInstanceOf(DomainRuleViolation.class).hasMessageContaining("Часът е зает");
    }

    @Test
    void patientCannotMoveSomeoneElsesAppointment() {
        Appointment appointment = book(patient, 9);

        assertThatThrownBy(() -> appointments.rescheduleOwn(appointment.getId(), other.getId(), monday.atTime(11, 0)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void appointmentWithAStartedVisitCanNoLongerBeCancelledOrMoved() {
        Appointment appointment = book(patient, 9);
        visits.start(appointment.getId(), username(doctor));

        assertThatThrownBy(() -> appointments.cancelOwn(appointment.getId(), patient.getId()))
                .isInstanceOf(DomainRuleViolation.class).hasMessageContaining("започнал");
        assertThatThrownBy(() -> appointments.reschedule(appointment.getId(), monday.atTime(11, 0)))
                .isInstanceOf(DomainRuleViolation.class).hasMessageContaining("започнал");
    }

    @Test
    void noShowCannotBeMarkedBeforeTheAppointment() {
        Appointment appointment = book(patient, 9);

        assertThatThrownBy(() -> appointments.markNoShow(appointment.getId()))
                .isInstanceOf(DomainRuleViolation.class);
    }

    @Test
    void waitingPatientIsToldOnceWhenATimeIsFreed() {
        Appointment first = book(patient, 9);
        Appointment second = book(patient, 10);
        waitlist.join(other, doctor.getId(), monday);

        appointments.cancelOwn(first.getId(), patient.getId());
        appointments.rescheduleOwn(second.getId(), patient.getId(), monday.plusDays(1).atTime(9, 0));

        assertThat(messagesOf(other)).filteredOn(message -> message.contains("Освободи се час")).hasSize(1);
        assertThat(waitlist.entriesOf(other)).allMatch(entry -> entry.isNotified());
    }

    @Test
    void movingAnAppointmentAlsoTellsTheWaitingPatients() {
        Appointment appointment = book(patient, 9);
        waitlist.join(other, doctor.getId(), monday);

        appointments.rescheduleOwn(appointment.getId(), patient.getId(), monday.plusDays(1).atTime(9, 0));

        assertThat(messagesOf(other)).anyMatch(message -> message.contains("Освободи се час"));
    }

    @Test
    void waitingForAnotherDayIsNotToldAndTheSameEntryIsNotAddedTwice() {
        Appointment appointment = book(patient, 9);
        waitlist.join(other, doctor.getId(), monday.plusDays(1));

        appointments.cancelOwn(appointment.getId(), patient.getId());

        assertThat(messagesOf(other)).isEmpty();
        assertThatThrownBy(() -> waitlist.join(other, doctor.getId(), monday.plusDays(1)))
                .isInstanceOf(DomainRuleViolation.class);
    }

    @Test
    void reminderIsSentTheEveningBeforeAndOnlyOnce() {
        book(patient, 9);
        Appointment cancelled = book(other, 10);
        appointments.cancelOwn(cancelled.getId(), other.getId());
        ReminderService evening = remindersAt(monday.minusDays(1).atTime(18, 0));

        evening.remindDue();
        evening.remindDue();

        assertThat(messagesOf(patient)).filteredOn(message -> message.contains("Напомняне")).hasSize(1);
        assertThat(messagesOf(other)).noneMatch(message -> message.contains("Напомняне"));
    }

    @Test
    void reminderMissedInTheEveningIsSentInTheMorning() {
        book(patient, 9);

        remindersAt(monday.minusDays(1).atTime(12, 0)).remindDue();
        assertThat(messagesOf(patient)).noneMatch(message -> message.contains("Напомняне"));

        remindersAt(monday.atTime(7, 30)).remindDue();
        assertThat(messagesOf(patient)).filteredOn(message -> message.contains("Напомняне")).hasSize(1);
    }

    @Test
    void movedAppointmentIsRemindedAgain() {
        Appointment appointment = book(patient, 9);
        remindersAt(monday.minusDays(1).atTime(18, 0)).remindDue();

        appointments.rescheduleOwn(appointment.getId(), patient.getId(), monday.plusDays(2).atTime(9, 0));

        assertThat(remindersAt(monday.plusDays(1).atTime(18, 0)).remindFor(monday.plusDays(2))).isPositive();
    }

    @Test
    void packageIsBookedAsOneAppointmentAndBilledByService() {
        var check = catalog.packages().stream().filter(p -> p.getCode().equals("PKG-CHECK")).findFirst().orElseThrow();
        Appointment appointment = appointments.bookPackage(patient.getId(), doctor.getId(), check.getId(),
                monday.atTime(9, 0));
        assertThat(appointment.getEndsAt()).isEqualTo(monday.atTime(9, 45));

        Visit visit = visits.start(appointment.getId(), username(doctor));
        visits.updateExamination(visit.getId(), username(doctor), null, "j06.9", null, null);
        visits.close(visit.getId(), username(doctor));
        Invoice invoice = billing.invoice(visit.getId());

        assertThat(invoice.getLines()).hasSize(3);
        assertThat(invoice.getTotal()).isEqualTo(Money.ofEuros("115,00"));
        assertThat(invoice.getPatientPart()).isEqualTo(Money.ofEuros("46,00"));
        assertThat(billing.stornoable(List.of(invoice))).containsExactly(invoice.getId());
        billing.storno(invoice.getId());
        assertThat(billing.stornoable(List.of(invoice))).isEmpty();
    }

    @Test
    void serviceWithoutAPriceOnThatDayCannotBeBooked() {
        var later = catalog.addService(TestData.uniqueName("svc"), "Нова услуга", 20, 0, Money.ofEuros("10,00"),
                monday.plusDays(1));

        assertThatThrownBy(() -> appointments.book(patient.getId(), doctor.getId(), later.getId(), monday.atTime(9, 0)))
                .isInstanceOf(DomainRuleViolation.class).hasMessageContaining("Няма цена");
    }

    @Test
    void patientIsToldThatALabResultIsReadyWithoutTheValue() {
        Visit visit = visits.start(book(patient, 9).getId(), username(doctor));
        var order = labs.order(visit.getId(), doctor.getUserAccount().getUsername(), catalog.labTests().get(0).getId());

        labs.enterResult(order.getId(), new BigDecimal("987.6"));

        assertThat(messagesOf(patient)).anyMatch(message -> message.contains("Готов е резултатът")
                && !message.contains("987"));
    }

    @Test
    void interactionWithAnEarlierPrescriptionIsAlsoReported() {
        Visit visit = visits.start(book(patient, 9).getId(), username(doctor));
        assertThat(prescribe(visit, "Варфарин").warnings()).isEmpty();

        var second = prescribe(visit, "Ибупрофен");

        assertThat(second.warnings()).anyMatch(warning -> warning.contains("Взаимодействие"));
        byte[] pdf = prescriptions.pdfForPatient(second.prescription().getId(), patient.getId()).content();
        assertThat(pdf).startsWith("%PDF".getBytes(StandardCharsets.US_ASCII));
    }

    @Test
    void workloadComparesBookedTimeWithWorkingTimeWithoutAbsences() {
        book(patient, 9); // 20 minutes
        staff.addUnavailability(doctor.getId(), monday.atTime(12, 0), monday.atTime(20, 0), "обучение");

        // works 08:00–16:00 but is away after 12:00, so 4 hours are left
        assertThat(reports.build("workload", new ReportPeriod(monday, monday)).rows())
                .contains(List.of(doctor.fullName(), "1", "0,3", "4,0", "8%"));
    }

    private Appointment book(Patient who, int hour) {
        Long service = catalog.services().stream().filter(s -> s.getCode().equals("GP-CONS")).findFirst()
                .orElseThrow().getId();
        return appointments.book(who.getId(), doctor.getId(), service, monday.atTime(hour, 0));
    }

    private PrescriptionService.Result prescribe(Visit visit, String medicine) {
        Long id = medicines.findAll().stream().filter(m -> m.getName().equals(medicine)).findFirst()
                .orElseThrow().getId();
        return prescriptions.issue(visit.getId(), username(doctor),
                List.of(new PrescriptionService.ItemRequest(id, "1 таблетка", 1, 7)));
    }

    private ReminderService remindersAt(LocalDateTime now) {
        ZoneId zone = ZoneId.systemDefault();
        return new ReminderService(appointmentRepository, notifier, Clock.fixed(now.atZone(zone).toInstant(), zone));
    }

    private List<String> messagesOf(Patient who) {
        return notifications.inbox(who.getUserAccount()).stream().map(Notification::getMessage).toList();
    }

    private static String username(Staff employee) {
        return employee.getUserAccount().getUsername();
    }
}
