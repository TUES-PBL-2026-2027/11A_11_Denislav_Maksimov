package bg.elsys.clinic.service;

import bg.elsys.clinic.domain.AuditAction;
import bg.elsys.clinic.domain.DomainRuleViolation;
import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.UserAccount;
import bg.elsys.clinic.repository.UserAccountRepository;
import bg.elsys.clinic.service.event.PasswordReset;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Creates accounts, checks passwords and keeps the failed-login counter.
 */
@Service
public class AccountService {

    static final Pattern USERNAME_FORMAT = Pattern.compile("[A-Za-z0-9_.-]{3,32}");
    static final int MIN_PASSWORD_LENGTH = 8;
    /** BCrypt uses only the first 72 bytes of a password, so longer ones would be silently cut. */
    static final int MAX_PASSWORD_LENGTH = 72;

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final AuditService audit;
    private final ApplicationEventPublisher events;

    public AccountService(UserAccountRepository accounts, PasswordEncoder passwordEncoder, Clock clock,
                          AuditService audit, ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.audit = audit;
        this.events = events;
    }

    @Transactional
    public UserAccount createAccount(String username, String rawPassword, Role role) {
        if (username == null || !USERNAME_FORMAT.matcher(username.trim()).matches()) {
            throw new IllegalArgumentException("Потребителското име трябва да е от 3 до 32 букви, цифри, "
                    + "точка, тире или долна черта");
        }
        requirePasswordRules(rawPassword);
        String trimmed = username.trim();
        if (accounts.existsByUsernameIgnoreCase(trimmed)) {
            throw new DomainRuleViolation("Потребителското име е заето");
        }
        return accounts.save(new UserAccount(trimmed, passwordEncoder.encode(rawPassword), role));
    }

    @Transactional
    public void recordFailedLogin(String username) {
        accounts.findByUsernameIgnoreCase(username)
                .ifPresent(account -> account.recordFailedLogin(LocalDateTime.now(clock)));
    }

    @Transactional
    public void recordSuccessfulLogin(String username) {
        accounts.findByUsernameIgnoreCase(username).ifPresent(UserAccount::clearFailedLogins);
    }

    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword) {
        UserAccount account = accounts.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new DomainRuleViolation("Акаунтът не е намерен"));
        if (!passwordEncoder.matches(currentPassword, account.getPasswordHash())) {
            throw new DomainRuleViolation("Текущата парола е грешна");
        }
        requirePasswordRules(newPassword);
        account.changePasswordHash(passwordEncoder.encode(newPassword));
    }

    /**
     * Sets a new password for someone who forgot theirs, unlocks the account and ends its open sessions.
     * Administrators change their own password with {@link #changePassword}, which asks for the current one.
     */
    @Transactional
    public void resetPassword(String username, String newPassword) {
        UserAccount account = accounts.findByUsernameIgnoreCase(username == null ? "" : username.trim())
                .orElseThrow(() -> new DomainRuleViolation("Няма потребител с това име"));
        if (account.getUsername().equalsIgnoreCase(AuditService.currentUsername())) {
            throw new DomainRuleViolation("Своята парола сменете от „Моят профил“");
        }
        requirePasswordRules(newPassword);
        account.changePasswordHash(passwordEncoder.encode(newPassword));
        audit.record(AuditAction.UPDATE, "UserAccount", account.getId(), null);
        events.publishEvent(new PasswordReset(account.getUsername()));
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> findByUsername(String username) {
        return accounts.findByUsernameIgnoreCase(username);
    }

    @Transactional(readOnly = true)
    public boolean existsWithRole(Role role) {
        return accounts.existsByRole(role);
    }

    private static void requirePasswordRules(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Паролата трябва да е поне " + MIN_PASSWORD_LENGTH + " символа");
        }
        if (password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Паролата трябва да е най-много " + MAX_PASSWORD_LENGTH + " символа");
        }
    }
}
