# HANDOFF DOSSIER: `T3_neoforge_platform_base_and_vfx`
- **Zeitpunkt:** 2026-12-15T21:57:50
- **Vorheriger Worker:** GPU1-Coder (4 Versuche, 10:52)
- **Fehlerklasse:** OTHER – Build fehlgeschlagen (siehe Log)

## Betroffene Fehlerstellen
- Siehe Fehlerausgabe unten

## Bisheriger Arbeitsstand (git status)
```text
?? src/main/java/de/mts/syscore/platform/
```

## Letzte Gradle/JUnit-Ausgabe (Auszug)
```text
Reusing configuration cache.
> Task :processTestResources NO-SOURCE
> Task :generateModMetadata UP-TO-DATE
> Task :processResources UP-TO-DATE
> Task :createMinecraftArtifacts UP-TO-DATE

> Task :compileJava FAILED
/home/madmin/projects/syscore-core/.worktrees/T3_neoforge_platform_base_and_vfx/src/main/java/de/mts/syscore/platform/client/ui/SysCoreUiTheme.java:189: Fehler: Symbol nicht gefunden
        gui.drawString(font, text, x, y, color);
           ^
  Symbol: Methode drawString(Font,String,int,int,int)
  Ort: Variable gui von Typ GuiGraphicsExtractor
Hinweis: /home/madmin/projects/syscore-core/.worktrees/T3_neoforge_platform_base_and_vfx/src/main/java/de/mts/syscore/platform/blockentity/AbstractSysCoreBlockEntity.java verwendet oder überschreibt eine veraltete API.
Hinweis: Wiederholen Sie die Kompilierung mit -Xlint:deprecation, um Details zu erhalten.
1 Fehler

[Incubating] Problems report is available at: file:///home/madmin/projects/syscore-core/.worktrees/T3_neoforge_platform_base_and_vfx/build/reports/problems/problems-report.html

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':compileJava'.
> Compilation failed; see the compiler output below.
  Hinweis: /home/madmin/projects/syscore-core/.worktrees/T3_neoforge_platform_base_and_vfx/src/main/java/de/mts/syscore/platform/blockentity/AbstractSysCoreBlockEntity.java verwendet oder überschreibt eine veraltete API.
  Hinweis: Wiederholen Sie die Kompilierung mit -Xlint:deprecation, um Details zu erhalten.
  /home/madmin/projects/syscore-core/.worktrees/T3_neoforge_platform_base_and_vfx/src/main/java/de/mts/syscore/platform/client/ui/SysCoreUiTheme.java:189: Fehler: Symbol nicht gefunden
          gui.drawString(font, text, x, y, color);
             ^
    Symbol: Methode drawString(Font,String,int,int,int)
    Ort: Variable gui von Typ GuiGraphicsExtractor
  1 Fehler

* Try:
> Check your code and dependencies to fix the compilation error(s)
> Run with --scan to generate a Build Scan (powered by Develocity).

BUILD FAILED in 1s
4 actionable tasks: 1 executed, 3 up-to-date
Configuration cache entry reused.

```
