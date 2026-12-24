package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Notification;
import bg.elsys.clinic.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientOrderByCreatedAtDesc(UserAccount recipient);

    long countByRecipientAndReadAtIsNull(UserAccount recipient);
}
