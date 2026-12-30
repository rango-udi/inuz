package els.inuz.app.sample;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import static org.junit.jupiter.api.Assertions.*;

import com.tngtech.archunit.core.importer.ClassFileImporter;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ArchitectureTest {
    @Test
    void selectedModulesHaveValidPublicBoundaries() {
        var modules = ApplicationModules.of(SampleApplication.class);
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
        modules.verify();
    }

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
                        "els.inuz.feature..",
                        "els.inuz.app..")
                .check(classes);
    }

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
