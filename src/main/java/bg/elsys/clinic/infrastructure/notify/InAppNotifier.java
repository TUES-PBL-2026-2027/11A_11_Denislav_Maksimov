package bg.elsys.clinic.infrastructure.notify;

import bg.elsys.clinic.domain.Notification;
import bg.elsys.clinic.domain.UserAccount;
import bg.elsys.clinic.repository.NotificationRepository;
import bg.elsys.clinic.service.Notifier;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Stores notifications in the database. The user sees them on the "Известия" page.
 */
@Component
public class InAppNotifier implements Notifier {

    private final NotificationRepository notifications;
    private final Clock clock;

    public InAppNotifier(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    @Override
    public void notify(UserAccount recipient, String message) {
        if (recipient == null) {
            return; // a patient registered at the desk may have no login account
        }
        notifications.save(new Notification(recipient, message, LocalDateTime.now(clock)));
    }
}
