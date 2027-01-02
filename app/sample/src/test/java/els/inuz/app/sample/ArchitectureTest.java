package els.inuz.app.sample;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import static org.junit.jupiter.api.Assertions.*;

import com.tngtech.archunit.core.importer.ClassFileImporter;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Verifies real module boundaries and architectural rules, including fixtures that must fail
 * verification.
 */
class ArchitectureTest {
    /**
     * Builds the selected application model, requires the expected platform modules and verifies
     * that real bytecode dependencies obey the public boundaries.
     */
    @Test
    void selectedModulesHaveValidPublicBoundaries() {
        var modules = ApplicationModules.of(SampleApplication.class);
        assertTrue(
                modules.stream()
                        .anyMatch(
                                m ->
                                        m.getBasePackage()
                                                .getName()
                                                .equals("els.inuz.platform.settings")));
        assertTrue(
                modules.stream()
                        .anyMatch(
                                m ->
                                        m.getBasePackage()
                                                .getName()
                                                .equals("els.inuz.platform.core")));
        assertTrue(
                modules.stream()
                        .anyMatch(
                                m ->
                                        m.getBasePackage()
                                                .getName()
                                                .equals("els.inuz.platform.graphql")));
        assertTrue(
                modules.stream()
                        .anyMatch(
                                m ->
                                        m.getBasePackage()
                                                .getName()
                                                .equals("els.inuz.platform.notification")));
        modules.verify();
    }

    /**
     * Checks imported core bytecode to reject dependencies on other platform, feature or
     * application modules.
     */
    @Test
    void coreDoesNotDependOnOtherPlatformOrApplicationModules() {
        var classes = new ClassFileImporter().importPackages("els.inuz.platform.core");
        assertFalse(classes.isEmpty());
        noClasses()
                .that()
                .resideInAPackage("els.inuz.platform.core..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "els.inuz.platform.graphql..",
                        "els.inuz.platform.iam..",
                        "els.inuz.platform.tenancy..",
                        "els.inuz.platform.settings..",
                        "els.inuz.platform.notification..",
                        "els.inuz.feature..",
                        "els.inuz.app..")
                .check(classes);
    }

    /**
     * Rejects Spring/adapter coupling in domain and direct adapter/JPA/JDBC access in application
     * code.
     */
    @Test
    void domainAndApplicationLayersRespectTechnologyBoundaries() {
        var classes =
                new ClassFileImporter()
                        .withImportOption(
                                com.tngtech.archunit.core.importer.ImportOption.Predefined
                                        .DO_NOT_INCLUDE_TESTS)
                        .importPackages("els.inuz.platform", "els.inuz.feature");
        noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "..application..", "..adapter..")
                .check(classes);
        noClasses()
                .that()
                .resideInAPackage("..application..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "..adapter..",
                        "org.springframework.jdbc..",
                        "jakarta.persistence..",
                        "org.hibernate..")
                .check(classes);
    }

    /**
     * Runs deliberate violations and requires verifier failures, preventing a vacuous passing
     * architecture rule.
     */
    @Test
    void invalidModuleAndDomainDependenciesAreActuallyRejected() {
        assertThrows(
                org.springframework.modulith.core.Violations.class,
                () ->
                        ApplicationModules.of(els.inuz.testing.modules.TestApplication.class)
                                .verify());
        var invalid =
                new ClassFileImporter()
                        .importClasses(els.inuz.testing.domain.InvalidDomainFixture.class);
        assertThrows(
                AssertionError.class,
                () ->
                        noClasses()
                                .that()
                                .resideInAPackage("..domain..")
                                .should()
                                .dependOnClassesThat()
                                .resideInAPackage("org.springframework..")
                                .check(invalid));
    }
}
