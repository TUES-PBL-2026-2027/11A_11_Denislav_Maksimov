package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.MedicalService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicalServiceRepository extends JpaRepository<MedicalService, Long> {

    List<MedicalService> findAllByOrderByNameAsc();
}
