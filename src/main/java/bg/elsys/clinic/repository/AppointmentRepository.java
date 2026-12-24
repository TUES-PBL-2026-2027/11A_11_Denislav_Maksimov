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

    /**
     * Active appointments of a doctor that overlap [start, end). Pass the id of the appointment being
     * moved as {@code excludeId}, or 0 when booking a new one: no real id is 0.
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

    List<Appointment> findByDoctorAndStartsAtBetweenOrderByStartsAtAsc(Staff doctor,
                                                                       LocalDateTime from,
                                                                       LocalDateTime to);

    List<Appointment> findByPatientOrderByStartsAtDesc(Patient patient);

    List<Appointment> findByStatusInAndStartsAtBetween(Collection<AppointmentStatus> statuses,
                                                       LocalDateTime from, LocalDateTime to);

    List<Appointment> findByStartsAtBetween(LocalDateTime from, LocalDateTime to);
}
