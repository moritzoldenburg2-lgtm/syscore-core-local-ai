# HANDOFF DOSSIER: `T2B_multiblock_crafting_and_manual_core`
- **Zeitpunkt:** 2026-12-15T21:40:13
- **Vorheriger Worker:** GPU0-Coder (4 Versuche, 13:18)
- **Fehlerklasse:** TEST – 16 Test(s) fehlgeschlagen

## Betroffene Fehlerstellen
- `CraftingLogicTest > testAutocrafterCraftsUntilOutputBufferIsFull`
- `CraftingLogicTest > testAutocrafterHaltsWithoutSufficientInputs`
- `CraftingLogicTest > testManualRegistryFallsBackToEnglish`
- `CraftingLogicTest > testManualRegistryLoadsGermanAndEnglishChapters`
- `CraftingLogicTest > testManualRegistryMergesAddonNamespaceAndSorts`
- `CraftingLogicTest > testWorkbenchGridCountsAndClearing`
- `StructureIndexTest > testCabinetPatternValidates`
- `StructureIndexTest > testCabinetRejectsWrongBlock`

## Bisheriger Arbeitsstand (git status)
```text
AM src/main/java/de/mts/syscore/core/NodePos.java
AM src/main/java/de/mts/syscore/core/multiblock/PortMode.java
?? src/main/java/de/mts/syscore/core/crafting/
?? src/main/java/de/mts/syscore/core/manual/
?? src/main/java/de/mts/syscore/core/multiblock/MultiblockPattern.java
?? src/main/java/de/mts/syscore/core/multiblock/MultiblockRegistry.java
?? src/main/java/de/mts/syscore/core/multiblock/MultiblockValidationResult.java
?? src/main/java/de/mts/syscore/core/multiblock/PatternRequirement.java
?? src/main/java/de/mts/syscore/core/multiblock/StructureIndex.java
?? src/test/java/de/mts/syscore/core/crafting/
?? src/test/java/de/mts/syscore/core/multiblock/
```

## Letzte Gradle/JUnit-Ausgabe (Auszug)
```text
Reusing configuration cache.
> Task :processTestResources NO-SOURCE
> Task :generateModMetadata UP-TO-DATE
> Task :processResources UP-TO-DATE
> Task :createMinecraftArtifacts UP-TO-DATE
> Task :compileJava
> Task :classes
> Task :compileTestJava
> Task :testClasses

> Task :test FAILED

CraftingLogicTest > testAutocrafterCraftsUntilOutputBufferIsFull FAILED
    java.lang.AssertionError at CraftingLogicTest.java:120

CraftingLogicTest > testAutocrafterHaltsWithoutSufficientInputs FAILED
    java.lang.AssertionError at CraftingLogicTest.java:120

CraftingLogicTest > testManualRegistryFallsBackToEnglish FAILED
    java.lang.NoClassDefFoundError at CraftingLogicTest.java:265
        Caused by: java.lang.ClassNotFoundException at CraftingLogicTest.java:265

CraftingLogicTest > testManualRegistryLoadsGermanAndEnglishChapters FAILED
    java.lang.NoClassDefFoundError at CraftingLogicTest.java:239
        Caused by: java.lang.ClassNotFoundException at CraftingLogicTest.java:239

CraftingLogicTest > testManualRegistryMergesAddonNamespaceAndSorts FAILED
    java.lang.NoClassDefFoundError at CraftingLogicTest.java:278
        Caused by: java.lang.ClassNotFoundException at CraftingLogicTest.java:278

CraftingLogicTest > testWorkbenchGridCountsAndClearing FAILED
    java.lang.AssertionError at CraftingLogicTest.java:120

StructureIndexTest > testCabinetPatternValidates FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:46

StructureIndexTest > testCabinetRejectsWrongBlock FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:46

StructureIndexTest > testCompletedStructureHasNoBuildTarget FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:46

StructureIndexTest > testFindAffectedControllersIgnoresOutsideChanges FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:46

StructureIndexTest > testLargeIndustrialPatternValidates FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:94

StructureIndexTest > testMissingAndWrongBlockDiffing FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:94

StructureIndexTest > testNextAutoBuildTargetIsBottomToTop FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:94

StructureIndexTest > testRegistryStoresPatterns FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:46

StructureIndexTest > testRotationForAllHorizontalFacings FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:64

StructureIndexTest > testUnregisterRemovesControllerFromIndex FAILED
    java.lang.IllegalArgumentException at StructureIndexTest.java:46

27 tests completed, 16 failed

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':test'.
> There were failing tests. See the report at: file:///home/madmin/projects/syscore-core/.worktrees/T2B_multiblock_crafting_and_manual_core/build/reports/tests/test/index.html

* Try:
> Run with --scan to generate a Build Scan (powered by Develocity).

BUILD FAILED in 2s
6 actionable tasks: 3 executed, 3 up-to-date
Configuration cache entry reused.

```
