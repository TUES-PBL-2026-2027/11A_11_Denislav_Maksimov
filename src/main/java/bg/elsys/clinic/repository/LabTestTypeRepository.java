package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.LabTestType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LabTestTypeRepository extends JpaRepository<LabTestType, Long> {

    List<LabTestType> findAllByOrderByNameAsc();
}
