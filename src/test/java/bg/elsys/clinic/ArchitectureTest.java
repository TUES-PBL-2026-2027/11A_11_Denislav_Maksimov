package bg.elsys.clinic;

import bg.elsys.clinic.domain.DomainRuleViolation;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.security.access.AccessDeniedException;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * The layers may only depend downwards: web -> service -> repository and domain.
 * The domain knows nothing about the others, and the web layer never talks to repositories directly.
 */
@AnalyzeClasses(packagesOf = ClinicApplication.class, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule controllersDoNotUseRepositories = noClasses()
            .that().resideInAPackage("..web..")
            .should().dependOnClassesThat().resideInAPackage("..repository..");

    @ArchTest
    static final ArchRule domainDoesNotDependOnOuterLayers = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage("..service..", "..web..", "..infrastructure..",
                    "..config..", "..security..", "..startup..", "..repository..");

    @ArchTest
    static final ArchRule pagesDoNotDecideBusinessRules = noClasses()
            .that().resideInAPackage("..web..")
            .should().callConstructor(DomainRuleViolation.class, String.class)
            .orShould().callConstructor(AccessDeniedException.class, String.class);

    @ArchTest
    static final ArchRule packagesDoNotDependOnEachOtherInACircle = slices()
            .matching("bg.elsys.clinic.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule servicesDoNotKnowTheWeb = noClasses()
            .that().resideInAPackage("..service..")
            .should().dependOnClassesThat().resideInAPackage("..web..");

    @ArchTest
    static final ArchRule pricingDoesNotUseRepositories = noClasses()
            .that().resideInAPackage("..pricing..")
            .should().dependOnClassesThat().resideInAPackage("..repository..");
}
