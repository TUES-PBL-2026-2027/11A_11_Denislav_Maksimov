package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.LabOrder;
import bg.elsys.clinic.domain.LabOrderStatus;
import bg.elsys.clinic.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface LabOrderRepository extends JpaRepository<LabOrder, Long> {

    List<LabOrder> findByVisitOrderByOrderedAtAsc(Visit visit);

    List<LabOrder> findByStatusInOrderByOrderedAtAsc(Collection<LabOrderStatus> statuses);
}
