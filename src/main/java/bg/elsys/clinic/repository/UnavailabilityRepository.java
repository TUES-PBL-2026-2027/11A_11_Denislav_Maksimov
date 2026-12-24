package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.Unavailability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface UnavailabilityRepository extends JpaRepository<Unavailability, Long> {

    List<Unavailability> findByStaffOrderByStartsAtAsc(Staff staff);

    @Query("""
            select u from Unavailability u
            where u.staff = :staff and u.startsAt < :end and u.endsAt > :start
            """)
    List<Unavailability> findOverlapping(@Param("staff") Staff staff,
                                         @Param("start") LocalDateTime start,
                                         @Param("end") LocalDateTime end);
}
