package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.LabOrder;
import bg.elsys.clinic.domain.LabResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LabResultRepository extends JpaRepository<LabResult, Long> {

    Optional<LabResult> findByLabOrder(LabOrder labOrder);
}
