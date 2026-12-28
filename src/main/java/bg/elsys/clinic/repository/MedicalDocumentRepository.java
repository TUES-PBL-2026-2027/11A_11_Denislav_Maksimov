package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MedicalDocumentRepository extends JpaRepository<MedicalDocument, Long> {

    List<MedicalDocument> findByVisitOrderByIssuedAtAsc(Visit visit);

    @Query("""
            select d from MedicalDocument d
            where d.visit.appointment.patient = :patient
            order by d.visit.appointment.startsAt desc, d.issuedAt
            """)
    List<MedicalDocument> findByPatient(@Param("patient") Patient patient);

    Optional<MedicalDocument> findByVerificationCode(String verificationCode);
}
