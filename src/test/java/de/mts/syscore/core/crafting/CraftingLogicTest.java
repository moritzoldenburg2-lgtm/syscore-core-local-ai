package de.mts.syscore.core.crafting;

import de.mts.syscore.core.manual.ManualChapter;
import de.mts.syscore.core.manual.ManualPage;
import de.mts.syscore.core.manual.ManualRegistry;
import junit.framework.TestCase;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure JVM tests for the extended workbench, the autocrafter and the JSON manual loader.
 */
public class CraftingLogicTest extends TestCase {

    private static final String LOG = "syscore:oak_log";
    private static final String PLANK = "syscore:oak_planks";
    private static final String STICK = "syscore:stick";

    private static final String EN_MANUAL = """
            {
              "chapters": [
                {
                  "chapterId": "intro",
                  "namespace": "syscore",
                  "sortOrder": 10,
                  "title": "Getting started",
                  "category": "basics",
                  "pages": [
                    {
                      "title": "Power",
                      "body": "Feed 400 V into the controller.",
                      "iconItemId": "syscore:energy_hatch",
                      "recipeId": "syscore:crafting/energy_hatch"
                    },
                    {
                      "title": "Casings",
                      "body": "Any dumb casing works."
                    }
                  ]
                },
                {
                  "chapterId": "industrial",
                  "namespace": "syscore",
                  "sortOrder": 20,
                  "title": "Industrial multiblocks",
                  "category": "machines",
                  "pages": [
                    {
                      "title": "17x20x4",
                      "body": "Build bottom to top."
                    }
                  ]
                }
              ]
            }
            """;

    private static final String DE_MANUAL = """
            [
              {
                "chapterId": "intro",
                "namespace": "syscore",
                "sortOrder": 10,
                "title": "Erste Schritte",
                "category": "grundlagen",
                "pages": [
                  {
                    "title": "Strom",
                    "body": "Fuehre 400 V in den Controller.",
                    "iconItemId": "syscore:energy_hatch"
                  },
                  {
                    "title": "Gehaeuse",
                    "body": "Jeder einfache Kasten funktioniert."
                  }
                ]
              },
              {
                "chapterId": "industrial",
                "namespace": "syscore",
                "sortOrder": 20,
                "title": "Industrie-Multibloecke",
                "category": "maschinen",
                "pages": [
                  {
                    "title": "17x20x4",
                    "body": "Von unten nach oben bauen."
                  }
                ]
              }
            ]
            """;

    private static final String ADDON_DE_MANUAL = """
            {
              "chapters": [
                {
                  "chapterId": "reactors",
                  "namespace": "mts_addon",
                  "sortOrder": 5,
                  "title": "Reaktoren",
                  "category": "maschinen",
                  "pages": [
                    {
                      "title": "Kuehlung",
                      "body": "Kuehleblock unten platzieren."
                    }
                  ]
                }
              ]
            }
            """;

    private static void assertInt(String message, int expected, int actual) {
        if (expected != actual) {
            fail(message + " - expected:<" + expected + "> but was:<" + actual + ">");
        }
    }

    private static Map<String, Integer> mapOf(String key, int value) {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put(key, value);
        return map;
    }

    // ------------------------------------------------- extended workbench

    @Test
    public void testWorkbenchPullPlanFromAdjacentInventories() {
        ExtendedWorkbenchLogic workbench = new ExtendedWorkbenchLogic();
        workbench.setItem(0, LOG);
        workbench.setItem(1, LOG);
        workbench.setItem(2, LOG);

        Map<String, Integer> recipe = mapOf(LOG, 8);
        List<Map<String, Integer>> adjacent = new ArrayList<>();
        adjacent.add(mapOf(LOG, 5));
        adjacent.add(new LinkedHashMap<>(Map.of(LOG, 2, STICK, 4)));

        Map<String, Integer> plan = workbench.computePullPlan(recipe, workbench.gridCounts(), adjacent);

        assertInt("pull amount", 5, plan.getOrDefault(LOG, 0));
        assertFalse("unrelated items are not pulled", plan.containsKey(STICK));
        assertTrue("recipe can be crafted", workbench.canCraft(recipe, adjacent));

        int moved = workbench.applyPullPlan(plan, adjacent);

        assertInt("moved items", 5, moved);
        assertInt("grid filled", 8, workbench.countInGrid(LOG));
        assertInt("first inventory drained", 0, adjacent.get(0).getOrDefault(LOG, 0));
        assertInt("second inventory untouched", 2, adjacent.get(1).getOrDefault(LOG, 0));
        assertTrue("grid is full", !workbench.isGridEmpty());
    }

    @Test
    public void testWorkbenchPullPlanLimitedByAvailableItems() {
        ExtendedWorkbenchLogic workbench = new ExtendedWorkbenchLogic();
        Map<String, Integer> recipe = mapOf(LOG, 8);
        List<Map<String, Integer>> adjacent = new ArrayList<>();
        adjacent.add(mapOf(LOG, 3));

        Map<String, Integer> plan = workbench.computePullPlan(recipe, workbench.gridCounts(), adjacent);

        assertInt("only available items are pulled", 3, plan.getOrDefault(LOG, 0));
        assertFalse("not enough ingredients", workbench.canCraft(recipe, adjacent));
    }

    @Test
    public void testWorkbenchGridCountsAndClearing() {
        ExtendedWorkbenchLogic workbench = new ExtendedWorkbenchLogic();
        workbench.setItem(4, PLANK);
        workbench.setItem(8, PLANK);
        workbench.setItem(0, LOG);

        Map<String, Integer> counts = workbench.gridCounts();
        assertInt("planks in grid", 2, counts.getOrDefault(PLANK, 0));
        assertInt("logs in grid", 1, counts.getOrDefault(LOG, 0));
        assertInt("occupied slots", 3, workbench.occupiedSlots());
        assertInt("first free slot", 1, workbench.firstFreeSlot());
        assertFalse("grid is not empty", workbench.isGridEmpty());

        workbench.clearGrid();
        assertTrue("grid is empty", workbench.isGridEmpty());
        assertInt("occupied slots after clear", 0, workbench.occupiedSlots());
        assertInt("no items left", 0, workbench.gridCounts().size());
    }

    // ------------------------------------------------- autocrafter

    @Test
    public void testAutocrafterCraftsUntilOutputBufferIsFull() {
        Map<String, Integer> requiredInputs = mapOf(LOG, 2);
        AutocrafterLogic crafter = new AutocrafterLogic(requiredInputs, PLANK, 2);

        Map<String, Integer> inputBuffer = mapOf(LOG, 6);
        Map<String, Integer> outputBuffer = new LinkedHashMap<>();

        assertTrue("first cycle runs", crafter.tryCraft(inputBuffer, outputBuffer, 4));
        assertInt("output after first cycle", 2, outputBuffer.getOrDefault(PLANK, 0));
        assertInt("inputs after first cycle", 4, inputBuffer.getOrDefault(LOG, 0));

        assertTrue("second cycle runs", crafter.tryCraft(inputBuffer, outputBuffer, 4));
        assertInt("output after second cycle", 4, outputBuffer.getOrDefault(PLANK, 0));
        assertInt("inputs after second cycle", 2, inputBuffer.getOrDefault(LOG, 0));

        assertFalse("output buffer is full", crafter.tryCraft(inputBuffer, outputBuffer, 4));
        assertInt("inputs untouched", 2, inputBuffer.getOrDefault(LOG, 0));
        assertInt("output untouched", 4, outputBuffer.getOrDefault(PLANK, 0));
        assertInt("no cycles left", 0, crafter.maxCycles(inputBuffer, outputBuffer, 4));
    }

    @Test
    public void testAutocrafterHaltsWithoutSufficientInputs() {
        Map<String, Integer> required = new LinkedHashMap<>();
        required.put(LOG, 2);
        required.put(STICK, 1);
        AutocrafterLogic crafter = new AutocrafterLogic(required, PLANK, 1);

        Map<String, Integer> inputBuffer = mapOf(LOG, 4);
        Map<String, Integer> outputBuffer = new LinkedHashMap<>();

        assertFalse("missing sticks", crafter.tryCraft(inputBuffer, outputBuffer, 8));
        assertInt("inputs untouched", 4, inputBuffer.getOrDefault(LOG, 0));
        assertTrue("output buffer untouched", outputBuffer.isEmpty());

        inputBuffer.put(STICK, 1);
        assertInt("max cycles before craft", 1, crafter.maxCycles(inputBuffer, outputBuffer, 8));
        assertTrue("cycle runs now", crafter.tryCraft(inputBuffer, outputBuffer, 8));
        assertInt("logs left", 2, inputBuffer.getOrDefault(LOG, 0));
        assertFalse("sticks consumed", inputBuffer.containsKey(STICK));
        assertInt("output produced", 1, outputBuffer.getOrDefault(PLANK, 0));
        assertInt("max cycles after stick consumed", 0, crafter.maxCycles(inputBuffer, outputBuffer, 8));
        assertFalse("halts again without sticks", crafter.tryCraft(inputBuffer, outputBuffer, 8));
    }

    // ------------------------------------------------- manual registry

    @Test
    public void testManualRegistryLoadsGermanAndEnglishChapters() {
        ManualRegistry registry = new ManualRegistry();
        registry.loadFromJson("de_de", DE_MANUAL);
        registry.loadFromJson("en_us", EN_MANUAL);

        List<ManualChapter> german = registry.getChapters("de_de");
        assertInt("german chapters", 2, german.size());
        assertEquals("intro", german.get(0).chapterId());
        assertEquals("Erste Schritte", german.get(0).title());
        assertEquals("grundlagen", german.get(0).category());
        assertInt("pages", 2, german.get(0).pageCount());

        ManualPage powerPage = german.get(0).pages().get(0);
        assertEquals("Strom", powerPage.title());
        assertTrue("icon present", powerPage.hasIcon());
        assertFalse("no recipe link", powerPage.hasRecipe());

        List<ManualChapter> english = registry.getChapters("en_us");
        assertInt("english chapters", 2, english.size());
        assertEquals("Getting started", english.get(0).title());
        assertTrue("recipe link present", english.get(0).pages().get(0).hasRecipe());
        assertEquals("syscore:crafting/energy_hatch",
                english.get(0).pages().get(0).recipeId().orElseThrow());
    }

    @Test
    public void testManualRegistryFallsBackToEnglish() {
        ManualRegistry registry = new ManualRegistry();
        registry.loadFromJson("en_us", EN_MANUAL);

        List<ManualChapter> fallback = registry.getChapters("fr_fr");
        assertInt("fallback chapters", 2, fallback.size());
        assertEquals("Getting started", fallback.get(0).title());

        List<ManualChapter> empty = new ManualRegistry().getChapters("de_de");
        assertInt("no chapters at all", 0, empty.size());
    }

    @Test
    public void testManualRegistryMergesAddonNamespaceAndSorts() {
        ManualRegistry registry = new ManualRegistry();
        registry.loadFromJson("de_de", DE_MANUAL);
        registry.loadFromJson("de_de", ADDON_DE_MANUAL);

        List<ManualChapter> merged = registry.getChapters("de_de");
        assertInt("merged chapters", 3, merged.size());
        assertEquals("addon chapter sorts first", "mts_addon", merged.get(0).namespace());
        assertEquals("Reaktoren", merged.get(0).title());
        assertEquals("syscore:intro", merged.get(1).qualifiedId());
        assertEquals("syscore:industrial", merged.get(2).qualifiedId());
    }

    @Test
    public void testManualRegistryHandlesEscapesAndRejectsMalformedJson() {
        ManualRegistry registry = new ManualRegistry();
        String escapedJson = """
                {
                  "chapters": [
                    {
                      "chapterId": "safety",
                      "namespace": "syscore",
                      "sortOrder": 1,
                      "title": "Pr\\u00fcfung & \\"Sicherheit\\"",
                      "category": "grundlagen",
                      "pages": [
                        {
                          "title": "Zeile 1\\nZeile 2",
                          "body": "Pfad: C:\\\\syscore\\\\manual"
                        }
                      ]
                    }
                  ]
                }
                """;
        registry.loadFromJson("de_de", escapedJson);
        List<ManualChapter> chapters = registry.getChapters("de_de");
        assertInt("escaped chapter loaded", 1, chapters.size());
        assertEquals("Pr\u00fcfung & \"Sicherheit\"", chapters.get(0).title());
        assertEquals("Zeile 1\nZeile 2", chapters.get(0).pages().get(0).title());
        assertEquals("Pfad: C:\\syscore\\manual", chapters.get(0).pages().get(0).body());

        try {
            registry.loadFromJson("de_de", "{ \"chapters\": [ ");
            fail("Expected IllegalArgumentException for malformed JSON");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }
}
