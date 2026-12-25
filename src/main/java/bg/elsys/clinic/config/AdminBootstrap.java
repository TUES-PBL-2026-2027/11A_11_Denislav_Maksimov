package bg.elsys.clinic.config;

import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.service.AccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Creates the first administrator when the database has none. The password comes from CLINIC_ADMIN_PASSWORD;
 * if that is not set, a random one is generated and written to the log once, so it must be changed at once.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final String USERNAME = "admin";

    private final AccountService accounts;
    private final ClinicProperties properties;

    public AdminBootstrap(AccountService accounts, ClinicProperties properties) {
        this.accounts = accounts;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (accounts.existsWithRole(Role.ADMIN)) {
            return;
        }
        String configured = properties.adminPassword();
        if (configured != null && !configured.isBlank()) {
            accounts.createAccount(USERNAME, configured, Role.ADMIN);
            LOG.info("Created the administrator account '{}'.", USERNAME);
            return;
        }
        byte[] random = new byte[18];
        new SecureRandom().nextBytes(random);
        String generated = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        accounts.createAccount(USERNAME, generated, Role.ADMIN);
        LOG.warn("Created the administrator account '{}' with the temporary password {}. Change it at once.",
                USERNAME, generated);
    }
}
