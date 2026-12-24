package bg.elsys.clinic.repository;

import bg.elsys.clinic.domain.Icd10Code;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface Icd10Repository extends JpaRepository<Icd10Code, String> {

    List<Icd10Code> findTop20ByCodeContainingIgnoreCaseOrNameContainingIgnoreCaseOrderByCodeAsc(String code,
                                                                                               String name);
}
