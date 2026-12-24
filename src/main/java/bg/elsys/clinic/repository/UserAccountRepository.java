package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    /** Usernames are not case-sensitive: "Ana" and "ana" are the same account. */
    Optional<UserAccount> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByRole(Role role);
}
