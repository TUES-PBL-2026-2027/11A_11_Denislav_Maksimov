package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Notification;
import bg.elsys.clinic.domain.UserAccount;
import bg.elsys.clinic.repository.NotificationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** The in-system inbox of a user: reminders, waiting-list offers and lab results. */
@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Notification> inbox(UserAccount account) {
        return notifications.findByRecipientOrderByCreatedAtDesc(account);
    }

    @Transactional(readOnly = true)
    public long unreadCount(UserAccount account) {
        return notifications.countByRecipientAndReadAtIsNull(account);
    }

    @Transactional
    public void markRead(Long notificationId, UserAccount account) {
        Notification notification = notifications.findById(notificationId)
                .orElseThrow(() -> new DomainRuleViolation("Съобщението не е намерено"));
        if (!notification.getRecipient().getId().equals(account.getId())) {
            throw new AccessDeniedException("Това съобщение не е ваше");
        }
        notification.markRead(LocalDateTime.now(clock));
    }
}
