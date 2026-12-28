package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.DrugInteraction;
import bg.elsys.clinic.domain.Icd10Code;
import bg.elsys.clinic.domain.LabTestType;
import bg.elsys.clinic.domain.Medicine;
import bg.elsys.clinic.domain.MedicalService;
import bg.elsys.clinic.domain.Money;
import bg.elsys.clinic.domain.ServicePackage;
import bg.elsys.clinic.repository.DrugInteractionRepository;
import bg.elsys.clinic.repository.Icd10Repository;
import bg.elsys.clinic.repository.LabTestTypeRepository;
import bg.elsys.clinic.repository.MedicalServiceRepository;
import bg.elsys.clinic.repository.MedicineRepository;
import bg.elsys.clinic.repository.ServicePackageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * The price list, packages, medicines, laboratory tests and diagnosis codes. Changes are audited because
 * they change what patients pay.
 */
@Service
public class CatalogService {

    private final MedicalServiceRepository services;
    private final ServicePackageRepository packages;
    private final MedicineRepository medicines;
    private final DrugInteractionRepository interactions;
    private final LabTestTypeRepository labTests;
    private final Icd10Repository icd10;
    private final AuditService audit;

    public CatalogService(MedicalServiceRepository services, ServicePackageRepository packages,
                          MedicineRepository medicines, DrugInteractionRepository interactions,
                          LabTestTypeRepository labTests, Icd10Repository icd10, AuditService audit) {
        this.services = services;
        this.packages = packages;
        this.medicines = medicines;
        this.interactions = interactions;
        this.labTests = labTests;
        this.icd10 = icd10;
        this.audit = audit;
    }

    @Transactional
    public MedicalService addService(String code, String name, int durationMin, int nhifCoveragePct,
                                     Money price, LocalDate validFrom) {
        MedicalService service = new MedicalService(code, name, durationMin, nhifCoveragePct);
        service.addPrice(price, validFrom);
        MedicalService saved = services.save(service);
        audit.record(AuditAction.CREATE, "Service", saved.getId(), null);
        return saved;
    }

    /** A new price is valid from the given day; older prices stay for past visits. */
    @Transactional
    public void addPrice(Long serviceId, Money price, LocalDate validFrom) {
        MedicalService service = service(serviceId);
        service.addPrice(price, validFrom);
        audit.record(AuditAction.UPDATE, "Service", serviceId, null);
    }

    @Transactional
    public ServicePackage createPackage(String code, String name, List<Long> serviceIds) {
        List<MedicalService> items = serviceIds.stream().map(this::service).toList();
        ServicePackage saved = packages.save(new ServicePackage(code, name, items));
        audit.record(AuditAction.CREATE, "ServicePackage", saved.getId(), null);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<MedicalService> services() {
        return services.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<ServicePackage> packages() {
        return packages.findAllByOrderByNameAsc();
    }

    @Transactional
    public Medicine addMedicine(String name, String activeSubstance) {
        return medicines.save(new Medicine(name, activeSubstance));
    }

    @Transactional(readOnly = true)
    public List<Medicine> medicines() {
        return medicines.findAllByOrderByNameAsc();
    }

    @Transactional
    public DrugInteraction addInteraction(Long medicineAId, Long medicineBId, String warning) {
        return interactions.save(new DrugInteraction(medicine(medicineAId), medicine(medicineBId), warning));
    }

    @Transactional
    public LabTestType addLabTest(String code, String name, String unit, BigDecimal refMin, BigDecimal refMax) {
        return labTests.save(new LabTestType(code, name, unit, refMin, refMax));
    }

    @Transactional(readOnly = true)
    public List<LabTestType> labTests() {
        return labTests.findAllByOrderByNameAsc();
    }

    /** Diagnosis search by code or by part of the name. Empty text gives no results. */
    @Transactional(readOnly = true)
    public List<Icd10Code> searchIcd10(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String term = text.trim();
        return icd10.findTop20ByCodeContainingIgnoreCaseOrNameContainingIgnoreCaseOrderByCodeAsc(term, term);
    }

    @Transactional(readOnly = true)
    public MedicalService service(Long id) {
        return services.findById(id)
                .orElseThrow(() -> new DomainRuleViolation("Услугата не е намерена"));
    }

    @Transactional(readOnly = true)
    public ServicePackage servicePackage(Long id) {
        return packages.findById(id)
                .orElseThrow(() -> new DomainRuleViolation("Пакетът не е намерен"));
    }

    private Medicine medicine(Long id) {
        return medicines.findById(id)
                .orElseThrow(() -> new DomainRuleViolation("Лекарството не е намерено"));
    }
}
