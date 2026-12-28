package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.AuditLogEntry;
import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Prescription;
import bg.elsys.clinic.domain.UserAccount;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.service.AccountService;
import bg.elsys.clinic.service.AppointmentService;
import bg.elsys.clinic.service.AuditService;
import bg.elsys.clinic.service.DocumentService;
import bg.elsys.clinic.service.LabService;
import bg.elsys.clinic.service.MedicalRecordService;
import bg.elsys.clinic.service.NotificationService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.PrescriptionService;
import bg.elsys.clinic.service.WaitlistService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.stream.Collectors;

/** The patient's own pages: appointments, visits, prescriptions, documents, lab results and who has read the card. */
@Controller
@RequestMapping("/patient")
public class PatientPageController {

    private final PatientService patients;
    private final AccountService accounts;
    private final AppointmentService appointments;
    private final BookingForm booking;
    private final WaitlistService waitlist;
    private final PrescriptionService prescriptions;
    private final MedicalRecordService records;
    private final DocumentService documents;
    private final LabService labs;
    private final NotificationService notifications;
    private final AuditService audit;

    PatientPageController(PatientService patients, AccountService accounts, AppointmentService appointments,
                                 BookingForm booking, WaitlistService waitlist, PrescriptionService prescriptions,
                                 MedicalRecordService records, DocumentService documents, LabService labs,
                                 NotificationService notifications, AuditService audit) {
        this.patients = patients;
        this.accounts = accounts;
        this.appointments = appointments;
        this.booking = booking;
        this.waitlist = waitlist;
        this.prescriptions = prescriptions;
        this.records = records;
        this.documents = documents;
        this.labs = labs;
        this.notifications = notifications;
        this.audit = audit;
    }

    @GetMapping({"", "/"})
    public String home(Authentication auth, Model model,
                       @RequestParam(required = false) String doctorId,
                       @RequestParam(required = false) String serviceId,
                       @RequestParam(required = false) String date) {
        Patient patient = me(auth);
        UserAccount account = patient.getUserAccount();
        model.addAttribute("patient", patient);
        model.addAttribute("appointments", appointments.forPatient(patient));
        model.addAttribute("notifications", notifications.inbox(account));
        model.addAttribute("unread", notifications.unreadCount(account));
        List<Visit> visits = records.historyOf(patient);
        model.addAttribute("visits", visits);
        model.addAttribute("documents", visits.stream()
                .flatMap(visit -> documents.forVisit(visit).stream()).toList());
        model.addAttribute("labs", labs.resultsOf(patient));
        model.addAttribute("prescriptions", prescriptions.forPatient(patient).stream()
                .collect(Collectors.groupingBy(prescription -> prescription.getVisit().getId())));
        model.addAttribute("waiting", waitlist.entriesOf(patient));
        booking.fill(model, doctorId, serviceId, date, patient.getPersonalDoctor());
        return "patient/home";
    }

    @PostMapping("/book")
    public String book(Authentication auth, @RequestParam String doctorId, @RequestParam String serviceId,
                       @RequestParam String startsAt, RedirectAttributes redirect) {
        Patient patient = me(auth);
        BookingChoice.required(serviceId).book(appointments, patient.getId(), Inputs.requiredId(doctorId, "лекар"),
                Inputs.requiredDateTime(startsAt, "час"));
        redirect.addFlashAttribute("message", "Часът е записан.");
        return "redirect:/patient";
    }

    @PostMapping("/waitlist")
    public String waitlist(Authentication auth, @RequestParam String doctorId, @RequestParam String date,
                           RedirectAttributes redirect) {
        waitlist.join(me(auth), Inputs.requiredId(doctorId, "лекар"), Inputs.requiredDate(date, "дата"));
        redirect.addFlashAttribute("message", "Записани сте в списъка за чакане. Ще получите съобщение, ако се освободи час.");
        return "redirect:/patient";
    }

    @GetMapping("/appointments/{id}/reschedule")
    public String rescheduleForm(Authentication auth, @PathVariable Long id,
                                 @RequestParam(required = false) String date, Model model) {
        return booking.reschedule(model, appointments.getOwn(id, me(auth).getId()), date, "/patient",
                "/patient/appointments/" + id + "/reschedule");
    }

    @PostMapping("/appointments/{id}/reschedule")
    public String reschedule(Authentication auth, @PathVariable Long id, @RequestParam String startsAt,
                             RedirectAttributes redirect) {
        appointments.reschedule(id, Inputs.requiredDateTime(startsAt, "час"), me(auth).getId());
        redirect.addFlashAttribute("message", "Часът е пренасрочен.");
        return "redirect:/patient";
    }

    @PostMapping("/appointments/{id}/cancel")
    public String cancel(Authentication auth, @PathVariable Long id, RedirectAttributes redirect) {
        Patient patient = me(auth);
        appointments.cancel(id, patient.getId());
        redirect.addFlashAttribute("message", "Часът е отменен.");
        return "redirect:/patient";
    }

    @PostMapping("/profile")
    public String profile(Authentication auth, @RequestParam String phone, @RequestParam(required = false) String email,
                          @RequestParam(required = false) String address,
                          @RequestParam(required = false) String emergencyContact, RedirectAttributes redirect) {
        Patient patient = me(auth);
        patients.updateContact(patient.getId(), phone, email, address, emergencyContact);
        redirect.addFlashAttribute("message", "Данните са запазени.");
        return "redirect:/patient";
    }

    @GetMapping("/documents/{id}/pdf")
    public ResponseEntity<byte[]> documentPdf(Authentication auth, @PathVariable Long id) {
        Patient patient = me(auth);
        MedicalDocument document = documents.get(id);
        if (!document.getVisit().getAppointment().getPatient().getId().equals(patient.getId())) {
            throw new AccessDeniedException("Документът не е ваш");
        }
        return Downloads.pdf(documents.pdf(id), document.getNumber());
    }

    @GetMapping("/prescriptions/{id}/pdf")
    public ResponseEntity<byte[]> prescriptionPdf(Authentication auth, @PathVariable Long id) {
        Patient patient = me(auth);
        Prescription prescription = prescriptions.get(id);
        if (!prescription.getVisit().getAppointment().getPatient().getId().equals(patient.getId())) {
            throw new AccessDeniedException("Рецептата не е ваша");
        }
        return Downloads.pdf(prescriptions.pdf(id), prescription.getNumber());
    }

    /** Who has read the card. Reads by the patient's own account are left out, to show other people only. */
    @GetMapping("/access-log")
    public String accessLog(Authentication auth, Model model) {
        Patient patient = me(auth);
        String own = patient.getUserAccount().getUsername();
        List<AuditLogEntry> entries = audit.entriesForPatient(patient.getId()).stream()
                .filter(entry -> !own.equals(entry.getUsername()))
                .toList();
        model.addAttribute("patient", patient);
        model.addAttribute("entries", entries);
        return "access-log";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(Authentication auth, @PathVariable Long id) {
        notifications.markRead(id, me(auth).getUserAccount());
        return "redirect:/patient";
    }

    private Patient me(Authentication auth) {
        UserAccount account = accounts.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Няма такъв акаунт"));
        return patients.patientOf(account);
    }
}
