package els.inuz.app.sample;

import static org.junit.jupiter.api.Assertions.*;

import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

import els.inuz.platform.core.contract.error.ErrorCode;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/** Guards responsibility-package publication without opening internal module classes. */
class ContractPackagesTest {
    /**
     * Checks every public contract type against the actual Modulith named interface and excludes
     * public implementation types from it.
     */
    @Test
    void responsibilityPackagesRemainPublicWithoutExposingModuleInternals() throws Exception {
        var classes =
                new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("els.inuz.platform", "els.inuz.feature");
        for (var module : ApplicationModules.of(SampleApplication.class)) {
            String base = module.getBasePackage().getName();
            var contract = module.getNamedInterfaces().getByName("contract");
            for (var type : classes) {
                String location = type.getPackageName();
                if (!location.startsWith(base + ".")
                        || !type.getModifiers().contains(JavaModifier.PUBLIC)) continue;
                boolean isContract =
                        location.equals(base + ".contract")
                                || location.startsWith(base + ".contract.");
                Class<?> loaded = Class.forName(type.getName(), false, getClass().getClassLoader());
                if (isContract) {
                    assertTrue(contract.isPresent(), base);
                    assertTrue(contract.orElseThrow().contains(loaded), type.getName());
                } else if (contract.isPresent()) {
                    assertFalse(contract.orElseThrow().contains(loaded), type.getName());
                }
            }
        }
    }

    /**
     * Requires concrete ErrorCode implementations to reside in contract.error and checks that at
     * least one catalog was inspected.
     */
    @Test
    void moduleErrorCatalogsHaveOneDiscoverablePackage() {
        var classes =
                new ClassFileImporter()
                        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                        .importPackages("els.inuz.platform", "els.inuz.feature");
        int catalogs = 0;
        for (var type : classes) {
            if (type.isAssignableTo(ErrorCode.class) && !type.isInterface()) {
                catalogs++;
                assertTrue(type.getPackageName().endsWith(".contract.error"), type.getName());
            }
        }
        assertTrue(catalogs > 0, "At least one concrete error catalog must be checked");
    }
}
