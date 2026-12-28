package bg.elsys.clinic.web.page;

import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.service.DocumentService;
import bg.elsys.clinic.service.LabService;
import bg.elsys.clinic.service.MedicalRecordService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.PrescriptionService;
import bg.elsys.clinic.service.StaffService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** The patients' files as the doctor sees them. */
@Controller
@RequestMapping("/doctor")
public class DoctorPatientPageController {

    private final StaffService staff;
    private final MedicalRecordService records;
    private final PatientService patients;
    private final PrescriptionService prescriptions;
    private final DocumentService documents;
    private final LabService labs;
    private final PatientSearch search;
    private final MedicalProfileForms profile;

    DoctorPatientPageController(StaffService staff, MedicalRecordService records, PatientService patients,
                                PrescriptionService prescriptions, DocumentService documents, LabService labs,
                                PatientSearch search, MedicalProfileForms profile) {
        this.staff = staff;
        this.records = records;
        this.patients = patients;
        this.prescriptions = prescriptions;
        this.documents = documents;
        this.labs = labs;
        this.search = search;
        this.profile = profile;
    }

    @GetMapping("/patients")
    public String patients(@RequestParam(required = false) String q, Model model) {
        search.fill(model, q);
        return "doctor/patients";
    }

    /** A patient's history for the doctor. Opening the file is logged for the patient. */
    @GetMapping("/patients/{id}")
    public String patient(Authentication auth, @PathVariable Long id, Model model) {
        Patient patient = patients.openFile(id);
        model.addAttribute("doctor", me(auth));
        model.addAttribute("patient", patient);
        model.addAttribute("maskedEgn", patients.maskedEgn(patient));
        profile.fill(model, patient, "/doctor/patients/" + id);
        model.addAttribute("measurements", records.measurementsOf(patient));
        model.addAttribute("visits", records.historyOf(patient));
        model.addAttribute("prescriptions", prescriptions.forPatient(patient));
        model.addAttribute("documents", documents.forPatient(patient));
        model.addAttribute("labResults", labs.resultsOf(patient));
        return "doctor/patient";
    }

    @PostMapping("/search")
    public String search(@RequestParam String q, RedirectAttributes redirect) {
        return search.search(q, "/doctor/patients", "/doctor/patients/", redirect);
    }

    private Staff me(Authentication auth) {
        return staff.getByUsername(auth.getName());
    }
}
