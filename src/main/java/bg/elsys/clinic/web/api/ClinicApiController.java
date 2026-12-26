package bg.elsys.clinic.web.api;

import bg.elsys.clinic.domain.MedicalService;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.service.CatalogService;
import bg.elsys.clinic.service.PatientService;
import bg.elsys.clinic.service.ScheduleService;
import bg.elsys.clinic.service.StaffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Read-only JSON for the pages and for other programs: diagnosis search, free slots and patient search.
 * Booking and clinical writes stay in the page controllers, where the user is shown the result.
 */
@RestController
@RequestMapping("/api")
@Validated
@Tag(name = "Клиника", description = "Справочници, свободни часове и търсене на пациенти")
public class ClinicApiController {

    public record IcdItem(String code, String name) {
    }

    public record PatientSummary(Long id, String fullName, String maskedEgn, String phone) {
    }

    private final CatalogService catalog;
    private final StaffService staff;
    private final ScheduleService schedule;
    private final PatientService patients;

    public ClinicApiController(CatalogService catalog, StaffService staff, ScheduleService schedule,
                               PatientService patients) {
        this.catalog = catalog;
        this.staff = staff;
        this.schedule = schedule;
        this.patients = patients;
    }

    @GetMapping("/icd10")
    @Operation(summary = "Търсене в МКБ-10 по код или част от името")
    public List<IcdItem> icd10(@RequestParam @Size(max = 100) String q) {
        return catalog.searchIcd10(q).stream()
                .map(code -> new IcdItem(code.getCode(), code.getName()))
                .toList();
    }

    @GetMapping("/doctors/{doctorId}/slots")
    @Operation(summary = "Свободните часове на лекар за услуга и ден, като ISO дата и час")
    public List<String> slots(@PathVariable Long doctorId, @RequestParam @NotNull Long serviceId,
                              @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        Staff doctor = staff.get(doctorId);
        MedicalService service = catalog.service(serviceId);
        return schedule.freeSlots(doctor, service, date).stream().map(Object::toString).toList();
    }

    @GetMapping("/patients")
    @Operation(summary = "Търсене на пациент по име или телефон (само персонал)")
    public List<PatientSummary> patients(@RequestParam @Size(min = 2, max = 100) String q) {
        return patients.search(q).stream().map(this::summary).toList();
    }

    private PatientSummary summary(Patient patient) {
        return new PatientSummary(patient.getId(), patient.fullName(), patients.maskedEgn(patient), patient.getPhone());
    }
}
