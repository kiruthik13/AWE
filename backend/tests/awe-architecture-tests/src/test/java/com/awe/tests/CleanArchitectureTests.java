package com.awe.tests;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class CleanArchitectureTests {

    private final JavaClasses classes = new ClassFileImporter()
        .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
        .importPackages("com.awe");

    @Test
    void domainMustRemainIndependentOfApplicationInfrastructureAndApi() {
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "..service..", "..repository..", "..controller..", "..config..", "..worker..", "..dto..",
                "org.springframework.."
            )
            .check(classes);
    }

    @Test
    void applicationMustNotDependOnControllersOrWorkers() {
        noClasses().that().resideInAPackage("..service..")
            .should().dependOnClassesThat().resideInAnyPackage("..controller..", "..worker..")
            .check(classes);
    }
}
