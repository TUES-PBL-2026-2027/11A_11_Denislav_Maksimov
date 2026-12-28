package bg.elsys.clinic.security;

import bg.elsys.clinic.service.event.PasswordReset;
import bg.elsys.clinic.service.event.StaffDeactivated;
import org.springframework.context.event.EventListener;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

/**
 * Signs a user out of every browser when they are deactivated or get a new password from the administrator.
 * Their next click leads to the login page.
 */
@Component
public class SessionCloser {

    private final SessionRegistry sessions;

    public SessionCloser(SessionRegistry sessions) {
        this.sessions = sessions;
    }

    @EventListener
    public void onDeactivated(StaffDeactivated event) {
        signOut(event.username());
    }

    @EventListener
    public void onPasswordReset(PasswordReset event) {
        signOut(event.username());
    }

    private void signOut(String username) {
        sessions.getAllPrincipals().stream()
                .filter(principal -> principal instanceof UserDetails user
                        && user.getUsername().equalsIgnoreCase(username))
                .flatMap(principal -> sessions.getAllSessions(principal, false).stream())
                .forEach(SessionInformation::expireNow);
    }
}
