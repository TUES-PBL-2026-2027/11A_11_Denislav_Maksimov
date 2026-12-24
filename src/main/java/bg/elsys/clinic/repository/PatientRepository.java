package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Patient;
import bg.elsys.clinic.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    /** The ЕГН is searched through its keyed hash, because the number itself is stored encrypted. */
    Optional<Patient> findByEgnHmac(String egnHmac);

    Optional<Patient> findByUserAccount(UserAccount userAccount);

    @Query("""
            select p from Patient p
            where lower(p.firstName) like lower(concat('%', :text, '%'))
               or lower(p.lastName) like lower(concat('%', :text, '%'))
               or lower(concat(p.firstName, ' ', p.lastName)) like lower(concat('%', :text, '%'))
               or p.phone like concat('%', :text, '%')
            order by p.lastName, p.firstName
            """)
    List<Patient> searchByNameOrPhone(@Param("text") String text);
}
