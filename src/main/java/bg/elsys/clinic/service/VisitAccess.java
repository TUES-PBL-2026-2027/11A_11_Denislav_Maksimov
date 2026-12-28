package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Visit;
import bg.elsys.clinic.repository.VisitRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * Decides who may work with a visit. Everything that belongs to a visit asks here, so the rule is the same
 * for prescriptions, documents, laboratory orders and files.
 */
@Component
class VisitAccess {

    private final VisitRepository visits;
    private final StaffService staff;

    VisitAccess(VisitRepository visits, StaffService staff) {
        this.visits = visits;
        this.staff = staff;
    }

    /** The visit, if the user is its doctor. */
    Visit ofDoctor(Long visitId, String doctorUsername) {
        Visit visit = visits.findById(visitId)
                .orElseThrow(() -> new DomainRuleViolation("Визитата не е намерена"));
        requireDoctor(visit.getAppointment(), doctorUsername);
        return visit;
    }

    /** The visit, if the user is its doctor and it can still be changed. */
    Visit openOfDoctor(Long visitId, String doctorUsername) {
        Visit visit = ofDoctor(visitId, doctorUsername);
        visit.requireOpen();
        return visit;
    }

    void requireDoctor(Appointment appointment, String doctorUsername) {
        if (!appointment.getDoctor().getId().equals(staff.getByUsername(doctorUsername).getId())) {
            throw new AccessDeniedException("Този преглед е на друг лекар");
        }
    }

    void requirePatient(Appointment appointment, Long patientId) {
        if (!appointment.getPatient().getId().equals(patientId)) {
            throw new AccessDeniedException("Този преглед е на друг пациент");
        }
    }
}
