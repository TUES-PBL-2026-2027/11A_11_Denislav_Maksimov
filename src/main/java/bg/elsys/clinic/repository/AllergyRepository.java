package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Allergy;
import bg.elsys.clinic.domain.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AllergyRepository extends JpaRepository<Allergy, Long> {

    List<Allergy> findByPatientOrderBySubstanceAsc(Patient patient);
}
