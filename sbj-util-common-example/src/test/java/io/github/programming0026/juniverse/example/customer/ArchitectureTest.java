package io.github.programming0026.juniverse.example.customer;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideOutsideOfPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Keeps the dependency rule: the dependencies always point inwards, from the infrastructure to the application
 * and from the application to the domain. If someone breaks it, this test fails.
 *
 * @author Java Universe
 */
@AnalyzeClasses(packages = "io.github.programming0026.juniverse.example.customer",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    /** Package of the customer feature. */
    private static final String BASE = "io.github.programming0026.juniverse.example.customer";
    /**
     * Packages of the frameworks and of the library, which the domain and the application must not use.
     */
    private static final String[] FRAMEWORKS = {
        "org.springframework..", "jakarta..", "com.fasterxml..", "tools.jackson..", "io.swagger..",
        "io.github.programming0026.juniverse.common.."
    };

    /**
     * Not meant to be created: JUnit only reads its rules.
     */
    private ArchitectureTest() {
    }

    /**
     * The domain knows nothing of the application or the infrastructure.
     */
    @ArchTest
    static final ArchRule DOMAIN_DOES_NOT_DEPEND_ON_OTHER_LAYERS = noClasses()
            .that().resideInAPackage(BASE + ".domain..")
            .should().dependOnClassesThat().resideInAnyPackage(BASE + ".application..", BASE + ".infrastructure..");

    /**
     * The domain does not use Spring, Jakarta, Jackson, Swagger or the library.
     */
    @ArchTest
    static final ArchRule DOMAIN_HAS_NO_FRAMEWORK = noClasses()
            .that().resideInAPackage(BASE + ".domain..")
            .should().dependOnClassesThat().resideInAnyPackage(FRAMEWORKS);

    /**
     * The use cases know nothing of the web or the persistence.
     */
    @ArchTest
    static final ArchRule APPLICATION_DOES_NOT_DEPEND_ON_INFRASTRUCTURE = noClasses()
            .that().resideInAPackage(BASE + ".application..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".infrastructure..");

    /**
     * The use cases do not use Spring, Jakarta, Jackson, Swagger or the library, with one exception: the package
     * {@code pattern} of the library ({@code Try}, {@code Result}) is plain Java, with no framework in it, so
     * the use cases may use it.
     */
    @ArchTest
    static final ArchRule APPLICATION_HAS_NO_FRAMEWORK = noClasses()
            .that().resideInAPackage(BASE + ".application..")
            .should().dependOnClassesThat(resideInAnyPackage(FRAMEWORKS)
                    .and(resideOutsideOfPackage("io.github.programming0026.juniverse.common.pattern..")));

    /**
     * The web adapters do not use the persistence ones.
     */
    @ArchTest
    static final ArchRule WEB_AND_PERSISTENCE_DO_NOT_KNOW_EACH_OTHER_1 = noClasses()
            .that().resideInAPackage(BASE + ".infrastructure.web..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".infrastructure.persistence..");

    /**
     * The persistence adapters do not use the web ones.
     */
    @ArchTest
    static final ArchRule WEB_AND_PERSISTENCE_DO_NOT_KNOW_EACH_OTHER_2 = noClasses()
            .that().resideInAPackage(BASE + ".infrastructure.persistence..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".infrastructure.web..");
}
