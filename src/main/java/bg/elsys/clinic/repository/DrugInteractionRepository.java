package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.DrugInteraction;
import bg.elsys.clinic.domain.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DrugInteractionRepository extends JpaRepository<DrugInteraction, Long> {

    /** Interactions between any two of the given medicines, in either order. */
    @Query("""
            select d from DrugInteraction d
            where d.medicineA in :medicines and d.medicineB in :medicines
            """)
    List<DrugInteraction> findAmong(@Param("medicines") List<Medicine> medicines);
}
