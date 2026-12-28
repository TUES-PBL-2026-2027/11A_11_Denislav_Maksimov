package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Prescription;
import bg.elsys.clinic.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    List<Prescription> findByVisitOrderByIssuedOnAsc(Visit visit);

    @Query("""
            select p from Prescription p
            where p.visit.appointment.patient = :patient
            order by p.issuedOn desc, p.id desc
            """)
    List<Prescription> findByPatient(@Param("patient") Patient patient);
}
