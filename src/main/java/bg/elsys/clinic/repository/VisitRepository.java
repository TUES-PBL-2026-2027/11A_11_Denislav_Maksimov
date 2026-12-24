package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VisitRepository extends JpaRepository<Visit, Long> {

    Optional<Visit> findByAppointment(Appointment appointment);

    /** The patient's visits, newest first, for the medical history. */
    @Query("""
            select v from Visit v
            where v.appointment.patient = :patient
            order by v.appointment.startsAt desc
            """)
    List<Visit> findHistory(@Param("patient") Patient patient);

    @Query("""
            select v from Visit v
            where v.appointment.startsAt >= :from and v.appointment.startsAt < :to
            """)
    List<Visit> findStartedBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** Closed visits, newest first. Whether they have a standing invoice is decided by the billing service. */
    @Query("select v from Visit v where v.lockedAt is not null order by v.lockedAt desc")
    List<Visit> findClosed();
}
