package bg.elsys.clinic.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * A message shown inside the system to one user, for example an appointment reminder.
 */
@Entity
@Table(name = "notification")
public class Notification extends BaseEntity {

    static final int MAX_LENGTH = 500;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private UserAccount recipient;

    @Column(nullable = false, length = MAX_LENGTH)
    private String message;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    protected Notification() {
    }

    public Notification(UserAccount recipient, String message, LocalDateTime createdAt) {
        if (message == null || message.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Известието трябва да е от 1 до " + MAX_LENGTH + " знака");
        }
        this.recipient = recipient;
        this.message = message;
        this.createdAt = createdAt;
    }

    public void markRead(LocalDateTime now) {
        if (readAt == null) {
            this.readAt = now;
        }
    }

    public UserAccount getRecipient() {
        return recipient;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isRead() {
        return readAt != null;
    }
}
