package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.LabOrder;
import bg.elsys.clinic.domain.LabResult;
import bg.elsys.clinic.domain.LabTestType;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.LabOrderRepository;
import bg.elsys.clinic.repository.LabResultRepository;
import bg.elsys.clinic.repository.LabTestTypeRepository;
import bg.elsys.clinic.repository.VisitRepository;
import bg.elsys.clinic.service.event.LabResultReady;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Laboratory orders from a visit, and the results entered for them. A result is final once entered.
 */
@Service
public class LabService {

    /** One order with its result, if the result has been entered yet. */
    public record LabEntry(LabOrder order, Optional<LabResult> result) {
    }

    private final LabOrderRepository orders;
    private final LabResultRepository results;
    private final LabTestTypeRepository testTypes;
    private final VisitRepository visits;
    private final ApplicationEventPublisher events;
    private final AuditService audit;
    private final Clock clock;

    public LabService(LabOrderRepository orders, LabResultRepository results, LabTestTypeRepository testTypes,
                      VisitRepository visits, ApplicationEventPublisher events, AuditService audit, Clock clock) {
        this.orders = orders;
        this.results = results;
        this.testTypes = testTypes;
        this.visits = visits;
        this.events = events;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public LabOrder order(Long visitId, Long testTypeId) {
        Visit visit = visits.findById(visitId)
                .orElseThrow(() -> new DomainRuleViolation("Визитата не е намерена"));
        if (visit.isLocked()) {
            throw new DomainRuleViolation("Визитата е заключена; анализ не може да се поръча");
        }
        LabTestType testType = testTypes.findById(testTypeId)
                .orElseThrow(() -> new DomainRuleViolation("Видът анализ не е намерен"));
        LabOrder saved = orders.save(new LabOrder(visit, testType, LocalDateTime.now(clock)));
        audit.record(AuditAction.CREATE, "LabOrder", saved.getId(), visit.getAppointment().getPatient().getId());
        return saved;
    }

    @Transactional
    public void startTesting(Long orderId) {
        LabOrder order = get(orderId);
        order.startTesting();
        audit.record(AuditAction.UPDATE, "LabOrder", orderId, patientId(order));
    }

    @Transactional
    public LabResult enterResult(Long orderId, BigDecimal value) {
        LabOrder order = get(orderId);
        if (results.findByLabOrder(order).isPresent()) {
            throw new DomainRuleViolation("Резултатът вече е въведен");
        }
        LabResult result = results.save(LabResult.record(order, value, LocalDateTime.now(clock)));
        Patient patient = order.getVisit().getAppointment().getPatient();
        events.publishEvent(new LabResultReady(patient.getId(), order.getTestType().getName(),
                result.isOutOfRange()));
        audit.record(AuditAction.UPDATE, "LabResult", result.getId(), patient.getId());
        return result;
    }

    @Transactional(readOnly = true)
    public List<LabEntry> ordersOf(Visit visit) {
        return orders.findByVisitOrderByOrderedAtAsc(visit).stream()
                .map(order -> new LabEntry(order, results.findByLabOrder(order)))
                .toList();
    }

    /** Every lab order of a patient, with results. Reading them is logged for the patient. */
    @Transactional
    public List<LabEntry> resultsOf(Patient patient) {
        audit.record(AuditAction.READ, "LabResults", patient.getId(), patient.getId());
        List<LabEntry> all = new ArrayList<>();
        for (Visit visit : visits.findHistory(patient)) {
            all.addAll(ordersOf(visit));
        }
        return all;
    }

    @Transactional(readOnly = true)
    public List<LabOrder> pendingOrders() {
        return orders.findByStatusInOrderByOrderedAtAsc(List.of(
                bg.elsys.clinic.domain.LabOrderStatus.ORDERED,
                bg.elsys.clinic.domain.LabOrderStatus.IN_PROGRESS));
    }

    private LabOrder get(Long orderId) {
        return orders.findById(orderId)
                .orElseThrow(() -> new DomainRuleViolation("Поръчката не е намерена"));
    }

    private static Long patientId(LabOrder order) {
        return order.getVisit().getAppointment().getPatient().getId();
    }
}
