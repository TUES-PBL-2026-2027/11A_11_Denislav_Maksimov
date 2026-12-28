package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.WaitlistEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WaitlistRepository extends JpaRepository<WaitlistEntry, Long> {

    List<WaitlistEntry> findByPatientOrderByDesiredDateDesc(Patient patient);

    List<WaitlistEntry> findByDoctorAndNotifiedAtIsNullOrderByCreatedAtAsc(Staff doctor);

    boolean existsByPatientAndDoctorAndDesiredDateAndNotifiedAtIsNull(Patient patient, Staff doctor,
                                                                      LocalDate desiredDate);
}
