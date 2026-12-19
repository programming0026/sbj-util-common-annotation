package io.github.programming0026.juniverse.example.customer;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Keeps the dependency rule: the dependencies always point inwards, from the infrastructure to the application
 * and from the application to the domain. If someone breaks it, this test fails.
 */
@AnalyzeClasses(packages = "io.github.programming0026.juniverse.example.customer",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String BASE = "io.github.programming0026.juniverse.example.customer";
    private static final String[] FRAMEWORKS = {
        "org.springframework..", "jakarta..", "com.fasterxml..", "tools.jackson..", "io.swagger..",
        "io.github.programming0026.juniverse.common.."
    };

    private ArchitectureTest() {
    }

    @ArchTest
    static final ArchRule DOMAIN_DOES_NOT_DEPEND_ON_OTHER_LAYERS = noClasses()
            .that().resideInAPackage(BASE + ".domain..")
            .should().dependOnClassesThat().resideInAnyPackage(BASE + ".application..", BASE + ".infrastructure..");

    @ArchTest
    static final ArchRule DOMAIN_HAS_NO_FRAMEWORK = noClasses()
            .that().resideInAPackage(BASE + ".domain..")
            .should().dependOnClassesThat().resideInAnyPackage(FRAMEWORKS);

    @ArchTest
    static final ArchRule APPLICATION_DOES_NOT_DEPEND_ON_INFRASTRUCTURE = noClasses()
            .that().resideInAPackage(BASE + ".application..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".infrastructure..");

    @ArchTest
    static final ArchRule APPLICATION_HAS_NO_FRAMEWORK = noClasses()
            .that().resideInAPackage(BASE + ".application..")
            .should().dependOnClassesThat().resideInAnyPackage(FRAMEWORKS);

    @ArchTest
    static final ArchRule WEB_AND_PERSISTENCE_DO_NOT_KNOW_EACH_OTHER_1 = noClasses()
            .that().resideInAPackage(BASE + ".infrastructure.web..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".infrastructure.persistence..");

    @ArchTest
    static final ArchRule WEB_AND_PERSISTENCE_DO_NOT_KNOW_EACH_OTHER_2 = noClasses()
            .that().resideInAPackage(BASE + ".infrastructure.persistence..")
            .should().dependOnClassesThat().resideInAPackage(BASE + ".infrastructure.web..");
}
