package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Appointment;
import bg.elsys.clinic.domain.AppointmentStatus;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Given as {@code excludeId} when no appointment is left out: no real id is 0. */
    long NO_APPOINTMENT = 0L;

    /**
     * Active appointments of a doctor that overlap [start, end). Pass the id of the appointment being
     * moved as {@code excludeId}, or {@link #NO_APPOINTMENT} when booking a new one.
     */
    @Query("""
            select a from Appointment a
            where a.doctor = :doctor
              and a.status in (AppointmentStatus.BOOKED, AppointmentStatus.CONFIRMED)
              and a.startsAt < :end and a.endsAt > :start
              and a.id <> :excludeId
            """)
    List<Appointment> findActiveOverlapping(@Param("doctor") Staff doctor,
                                            @Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end,
                                            @Param("excludeId") long excludeId);

    List<Appointment> findByPatientOrderByStartsAtDesc(Patient patient);

    /** The doctor's appointments that start in [from, to), in the order of the day. */
    @Query("""
            select a from Appointment a
            where a.doctor = :doctor and a.startsAt >= :from and a.startsAt < :to
            order by a.startsAt
            """)
    List<Appointment> findOfDoctorBetween(@Param("doctor") Staff doctor, @Param("from") LocalDateTime from,
                                          @Param("to") LocalDateTime to);

    /** Appointments with one of the statuses that start in [from, to). */
    @Query("""
            select a from Appointment a
            where a.status in :statuses and a.startsAt >= :from and a.startsAt < :to
            """)
    List<Appointment> findWithStatusBetween(@Param("statuses") Collection<AppointmentStatus> statuses,
                                            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
