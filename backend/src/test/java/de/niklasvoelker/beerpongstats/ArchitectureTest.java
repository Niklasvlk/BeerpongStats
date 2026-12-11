package de.niklasvoelker.beerpongstats;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * Hält die Richtung zwischen den Kontexten fest: invitation/match -> group -> account -> platform. Damit können auch
 * keine Zyklen zwischen ihnen entstehen. Das Root-Paket (Anwendung und ApiExceptionHandler) darf alle kennen.
 * <p>
 * {@code devdata} (Testdaten für lokale Entwicklung) sitzt ganz oben: Es darf alle Kontexte nutzen, aber niemand es.
 * <p>
 * Innerhalb der Kontexte gilt api -> service -> repository -> model. Schichten überspringen ist erlaubt.
 */
@AnalyzeClasses(packagesOf = BeerpongStatsApplication.class, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String ROOT = "de.niklasvoelker.beerpongstats";

    @ArchTest
    static final ArchRule contextsDependOnlyInOneDirection = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("account").definedBy(ROOT + ".account..")
            .layer("group").definedBy(ROOT + ".group..")
            .layer("invitation").definedBy(ROOT + ".invitation..")
            .layer("match").definedBy(ROOT + ".match..")
            .layer("platform").definedBy(ROOT + ".platform..")
            .layer("devdata").definedBy(ROOT + ".devdata..")
            .whereLayer("devdata").mayNotBeAccessedByAnyLayer()
            .whereLayer("invitation").mayOnlyBeAccessedByLayers("devdata")
            .whereLayer("match").mayOnlyBeAccessedByLayers("devdata")
            .whereLayer("group").mayOnlyBeAccessedByLayers("invitation", "match", "devdata")
            .whereLayer("account").mayOnlyBeAccessedByLayers("group", "invitation", "match", "devdata")
            .whereLayer("platform").mayOnlyBeAccessedByLayers("account", "group", "invitation", "match", "devdata");

    // Ein neues Paket muss oben eingeordnet werden, sonst wäre es von der Regel ausgenommen
    @ArchTest
    static final ArchRule everyClassBelongsToAKnownPackage = classes()
            .should().resideInAnyPackage(ROOT, ROOT + ".account..", ROOT + ".group..", ROOT + ".invitation..",
                    ROOT + ".match..", ROOT + ".platform..", ROOT + ".devdata..");

    @ArchTest
    static final ArchRule onlyTheApiLayerKnowsTheApi = noClasses()
            .that().resideInAnyPackage(ROOT + ".*.service..", ROOT + ".*.repository..", ROOT + ".*.model..",
                    ROOT + ".*.exception..", ROOT + ".*.security..")
            .should().dependOnClassesThat().resideInAPackage(ROOT + ".*.api..");

    @ArchTest
    static final ArchRule dataAndExceptionsDoNotKnowServices = noClasses()
            .that().resideInAnyPackage(ROOT + ".*.repository..", ROOT + ".*.model..", ROOT + ".*.exception..")
            .should().dependOnClassesThat().resideInAPackage(ROOT + ".*.service..");

    @ArchTest
    static final ArchRule modelAndExceptionsDoNotKnowRepositories = noClasses()
            .that().resideInAnyPackage(ROOT + ".*.model..", ROOT + ".*.exception..")
            .should().dependOnClassesThat().resideInAPackage(ROOT + ".*.repository..");
}
