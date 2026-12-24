package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Prescription;
import bg.elsys.clinic.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    List<Prescription> findByVisitOrderByIssuedOnAsc(Visit visit);
}
