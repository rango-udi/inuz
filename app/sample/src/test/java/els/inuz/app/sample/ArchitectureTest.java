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
                        "els.inuz.platform.graphql..", "els.inuz.feature..", "els.inuz.app..")
                .check(classes);
    }
}
