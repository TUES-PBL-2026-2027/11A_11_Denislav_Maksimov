package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.MedicalDocument;
import bg.elsys.clinic.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MedicalDocumentRepository extends JpaRepository<MedicalDocument, Long> {

    List<MedicalDocument> findByVisitOrderByIssuedAtAsc(Visit visit);

    Optional<MedicalDocument> findByVerificationCode(String verificationCode);
}
