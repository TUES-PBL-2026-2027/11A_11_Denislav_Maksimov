package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Attachment;
import bg.elsys.clinic.domain.Visit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    List<Attachment> findByVisitOrderByUploadedAtAsc(Visit visit);
}
