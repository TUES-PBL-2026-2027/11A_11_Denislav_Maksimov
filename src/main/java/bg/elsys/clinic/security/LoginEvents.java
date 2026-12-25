package bg.elsys.clinic.security;

import bg.elsys.clinic.service.AccountService;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Counts wrong passwords. The third wrong password in a row locks the account for 15 minutes;
 * a correct login resets the count.
 */
@Component
public class LoginEvents {

    private final AccountService accounts;

    public LoginEvents(AccountService accounts) {
        this.accounts = accounts;
    }

    @EventListener
    public void onWrongPassword(AuthenticationFailureBadCredentialsEvent event) {
        accounts.recordFailedLogin(event.getAuthentication().getName());
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        accounts.recordSuccessfulLogin(event.getAuthentication().getName());
    }
}
