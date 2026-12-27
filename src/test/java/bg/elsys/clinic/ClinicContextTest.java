package bg.elsys.clinic;

import bg.elsys.clinic.domain.Icd10Code;
import bg.elsys.clinic.repository.Icd10Repository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the whole application: Flyway runs the migrations, Hibernate checks the mappings against them,
 * and the reference data from V2 is present.
 */
@SpringBootTest
@ActiveProfiles("test")
class ClinicContextTest {

    @Autowired
    private Icd10Repository icd10;

    @Test
    void contextStartsAndReferenceDataIsLoaded() {
        assertThat(icd10.findById("J06.9")).map(Icd10Code::getName).isPresent();
    }
}
