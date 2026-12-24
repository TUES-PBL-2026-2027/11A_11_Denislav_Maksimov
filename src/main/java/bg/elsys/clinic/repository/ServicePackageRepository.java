package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.ServicePackage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ServicePackageRepository extends JpaRepository<ServicePackage, Long> {

    List<ServicePackage> findAllByOrderByNameAsc();
}
