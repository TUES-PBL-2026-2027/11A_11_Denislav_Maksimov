package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Role;
import bg.elsys.clinic.domain.Staff;
import bg.elsys.clinic.domain.UserAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StaffRepository extends JpaRepository<Staff, Long> {

    Optional<Staff> findByUserAccount(UserAccount userAccount);

    @Query("""
            select s from Staff s
            where s.userAccount.role = :role and s.active = true
            order by s.lastName, s.firstName
            """)
    List<Staff> findActiveByRole(@Param("role") Role role);

    /**
     * Locks the doctor's row until the end of the transaction. Two bookings for the same doctor
     * then run one after the other, so the second one sees the first one's appointment.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Staff s where s.id = :id")
    Optional<Staff> lockById(@Param("id") Long id);
}
