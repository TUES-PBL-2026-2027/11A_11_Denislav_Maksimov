package bg.elsys.clinic.security;

import bg.elsys.clinic.domain.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Arrays;
import java.util.Optional;

/**
 * Translates between the clinic's {@link Role} and the authority that Spring Security keeps for a signed-in user.
 */
public final class RoleAuthority {

    private static final String PREFIX = "ROLE_"; // the prefix that hasRole(...) of Spring Security expects

    private RoleAuthority() {
    }

    static GrantedAuthority of(Role role) {
        return new SimpleGrantedAuthority(PREFIX + role.name());
    }

    /** The role of the signed-in user, or empty when nobody is signed in. */
    public static Optional<Role> roleOf(Authentication user) {
        if (user == null) {
            return Optional.empty();
        }
        return Arrays.stream(Role.values())
                .filter(role -> user.getAuthorities().stream()
                        .anyMatch(granted -> of(role).getAuthority().equals(granted.getAuthority())))
                .findFirst();
    }
}
