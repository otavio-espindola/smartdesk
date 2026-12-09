package com.smartdesk;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class ArchitectureTest {

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.smartdesk");

    @Test
    void domainPackagesHaveNoCycles() {
        ArchRule rule = slices()
                .matching("com.smartdesk.(*)..")
                .should().beFreeOfCycles();
        assertDoesNotThrow(() -> rule.check(classes));
    }
}
