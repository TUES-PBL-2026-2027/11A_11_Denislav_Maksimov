package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.WorkingHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface WorkingHoursRepository extends JpaRepository<WorkingHours, Long> {

    List<WorkingHours> findByStaff(Staff staff);

    Optional<WorkingHours> findByStaffAndDayOfWeek(Staff staff, DayOfWeek dayOfWeek);
}
