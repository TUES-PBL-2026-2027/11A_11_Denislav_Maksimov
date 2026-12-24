package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.ChronicCondition;
import bg.elsys.clinic.domain.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChronicConditionRepository extends JpaRepository<ChronicCondition, Long> {

    List<ChronicCondition> findByPatientOrderByNameAsc(Patient patient);
}
