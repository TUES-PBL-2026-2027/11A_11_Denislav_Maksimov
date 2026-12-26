package bg.elsys.clinic.security;

import bg.elsys.clinic.domain.UserAccount;
import bg.elsys.clinic.repository.StaffRepository;
import bg.elsys.clinic.repository.UserAccountRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Loads a user for the login. The role becomes the authority ROLE_&lt;ROLE&gt;, and a locked account
 * is reported as locked, so the login fails before the password is even checked. A deactivated employee
 * cannot sign in either.
 */
@Service
public class ClinicUserDetailsService implements UserDetailsService {

    private final UserAccountRepository accounts;
    private final StaffRepository staff;
    private final Clock clock;

    public ClinicUserDetailsService(UserAccountRepository accounts, StaffRepository staff, Clock clock) {
        this.accounts = accounts;
        this.staff = staff;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        UserAccount account = accounts.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Няма такъв потребител"));
        return User.withUsername(account.getUsername())
                .password(account.getPasswordHash())
                .authorities(new SimpleGrantedAuthority("ROLE_" + account.getRole().name()))
                .accountLocked(account.isLockedAt(LocalDateTime.now(clock)))
                .disabled(staff.findByUserAccount(account).filter(employee -> !employee.isActive()).isPresent())
                .build();
    }
}
