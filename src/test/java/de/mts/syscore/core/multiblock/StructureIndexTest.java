package de.mts.syscore.core.multiblock;

import de.mts.syscore.core.api.DirectionAxis;
import de.mts.syscore.core.api.NodePos;
import de.mts.syscore.core.api.PortMode;
import junit.framework.TestCase;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Pure JVM tests for the multiblock engine: pattern resolution, rotation, bounding box based
 * controller lookup, missing/wrong diffing and deterministic auto build ordering.
 */
public class StructureIndexTest extends TestCase {

    private static final String CONTROLLER = "syscore:multiblock_controller";
    private static final String CASING = "syscore:structure_casing";
    private static final String CASING_ALT = "syscore:structure_casing_reinforced";
    private static final String HATCH = "syscore:energy_hatch";
    private static final String WRONG_BLOCK = "minecraft:stone";

    private static final int INDUSTRIAL_WIDTH = 17;
    private static final int INDUSTRIAL_HEIGHT = 20;
    private static final int INDUSTRIAL_DEPTH = 4;
    private static final int INDUSTRIAL_POSITIONS =
            INDUSTRIAL_WIDTH * INDUSTRIAL_HEIGHT * INDUSTRIAL_DEPTH;

    private StructureIndex index;

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        index = new StructureIndex();
    }

    // ---------------------------------------------------------------- helpers

    private static final NodePos ORIGIN = new NodePos(0, 0, 0);

    private static NodePos add(NodePos base, int dx, int dy, int dz) {
        return new NodePos(base.x() + dx, base.y() + dy, base.z() + dz);
    }

    private static MultiblockPattern cabinetPattern() {
        List<PatternRequirement> requirements = new ArrayList<>();
        requirements.add(PatternRequirement.controller(ORIGIN, CONTROLLER));
        requirements.add(new PatternRequirement(
                new NodePos(0, 1, 0),
                Set.of(CASING, CASING_ALT),
                CASING,
                false,
                false,
                Map.of(DirectionAxis.UP, PortMode.BIDIRECTIONAL)));
        return new MultiblockPattern("syscore:cabinet_1x2", 1, 2, 1, requirements);
    }

    private static MultiblockPattern workshopPattern() {
        List<PatternRequirement> requirements = new ArrayList<>();
        for (int y = 0; y < 2; y++) {
            for (int z = 0; z < 2; z++) {
                for (int x = 0; x < 2; x++) {
                    NodePos offset = new NodePos(x, y, z);
                    if (x == 0 && y == 0 && z == 0) {
                        requirements.add(PatternRequirement.controller(offset, CONTROLLER));
                    } else if (x == 1 && y == 0 && z == 1) {
                        requirements.add(PatternRequirement.hatch(
                                offset, HATCH, Map.of(DirectionAxis.UP, PortMode.OUTPUT)));
                    } else {
                        requirements.add(PatternRequirement.casing(offset, CASING));
                    }
                }
            }
        }
        return new MultiblockPattern("syscore:workshop_2x2x2", 2, 2, 2, requirements);
    }

    private static MultiblockPattern industrialPattern() {
        List<PatternRequirement> requirements = new ArrayList<>(INDUSTRIAL_POSITIONS);
        for (int y = 0; y < INDUSTRIAL_HEIGHT; y++) {
            for (int z = 0; z < INDUSTRIAL_DEPTH; z++) {
                for (int x = 0; x < INDUSTRIAL_WIDTH; x++) {
                    NodePos offset = new NodePos(x, y, z);
                    if (x == 0 && y == 0 && z == 0) {
                        requirements.add(new PatternRequirement(
                                offset, Set.of(CONTROLLER), CONTROLLER, true, false,
                                Map.of(DirectionAxis.UP, PortMode.OUTPUT)));
                    } else if (x == INDUSTRIAL_WIDTH - 1
                            && y == INDUSTRIAL_HEIGHT - 1
                            && z == INDUSTRIAL_DEPTH - 1) {
                        requirements.add(PatternRequirement.hatch(
                                offset, HATCH, Map.of(DirectionAxis.UP, PortMode.INPUT)));
                    } else {
                        requirements.add(new PatternRequirement(
                                offset, Set.of(CASING, CASING_ALT), CASING, false, false, Map.of()));
                    }
                }
            }
        }
        return new MultiblockPattern("syscore:industrial_17x20x4",
                INDUSTRIAL_WIDTH, INDUSTRIAL_HEIGHT, INDUSTRIAL_DEPTH, requirements);
    }

    private static String industrialBlockAt(int x, int y, int z) {
        if (x == 0 && y == 0 && z == 0) {
            return CONTROLLER;
        }
        if (x == INDUSTRIAL_WIDTH - 1 && y == INDUSTRIAL_HEIGHT - 1 && z == INDUSTRIAL_DEPTH - 1) {
            return HATCH;
        }
        return CASING;
    }

    private static Map<NodePos, String> fullIndustrialWorld(NodePos controller) {
        Map<NodePos, String> world = new HashMap<>();
        for (int y = 0; y < INDUSTRIAL_HEIGHT; y++) {
            for (int z = 0; z < INDUSTRIAL_DEPTH; z++) {
                for (int x = 0; x < INDUSTRIAL_WIDTH; x++) {
                    world.put(add(controller, x, y, z), industrialBlockAt(x, y, z));
                }
            }
        }
        return world;
    }

    private static void assertInt(String message, int expected, int actual) {
        if (expected != actual) {
            fail(message + " - expected:<" + expected + "> but was:<" + actual + ">");
        }
    }

    // ---------------------------------------------------------------- tests

    @Test
    public void testCabinetPatternValidates() {
        MultiblockPattern cabinet = cabinetPattern();
        NodePos controller = new NodePos(10, 64, -4);
        index.registerStructure(controller, cabinet, DirectionAxis.NORTH);

        Map<NodePos, String> world = new HashMap<>();
        world.put(controller, CONTROLLER);
        world.put(add(controller, 0, 1, 0), CASING_ALT);

        MultiblockValidationResult result = index.validate(controller, world::get);

        assertTrue("cabinet should be valid", result.valid());
        assertInt("matched positions", 2, result.matchedPositions().size());
        assertTrue("no missing positions", result.missingPositions().isEmpty());
        assertTrue("no wrong positions", result.wrongBlockPositions().isEmpty());
        assertInt("total positions", 2, result.totalPositions());
    }

    @Test
    public void testCabinetRejectsWrongBlock() {
        MultiblockPattern cabinet = cabinetPattern();
        NodePos controller = new NodePos(0, 64, 0);
        index.registerStructure(controller, cabinet, DirectionAxis.NORTH);

        Map<NodePos, String> world = new HashMap<>();
        world.put(controller, CONTROLLER);
        world.put(add(controller, 0, 1, 0), WRONG_BLOCK);

        MultiblockValidationResult result = index.validate(controller, world::get);

        assertFalse("cabinet with stone on top is invalid", result.valid());
        assertInt("matched positions", 1, result.matchedPositions().size());
        assertEquals(WRONG_BLOCK, result.wrongBlockPositions().get(add(controller, 0, 1, 0)));
        assertTrue("nothing is missing", result.missingPositions().isEmpty());
    }

    @Test
    public void testRotationForAllHorizontalFacings() {
        MultiblockPattern workshop = workshopPattern();
        NodePos controller = new NodePos(100, 70, -30);
        NodePos hatchOffset = new NodePos(1, 0, 1);

        Map<NodePos, PatternRequirement> north = workshop.resolveWorldPositions(controller, DirectionAxis.NORTH);
        Map<NodePos, PatternRequirement> east = workshop.resolveWorldPositions(controller, DirectionAxis.EAST);
        Map<NodePos, PatternRequirement> south = workshop.resolveWorldPositions(controller, DirectionAxis.SOUTH);
        Map<NodePos, PatternRequirement> west = workshop.resolveWorldPositions(controller, DirectionAxis.WEST);

        assertInt("north positions", 8, north.size());
        assertInt("east positions", 8, east.size());
        assertInt("south positions", 8, south.size());
        assertInt("west positions", 8, west.size());

        assertEquals("controller stays at the anchor",
                CONTROLLER, north.get(controller).displayBlockId());
        assertEquals("controller stays at the anchor",
                CONTROLLER, east.get(controller).displayBlockId());
        assertEquals("controller stays at the anchor",
                CONTROLLER, south.get(controller).displayBlockId());
        assertEquals("controller stays at the anchor",
                CONTROLLER, west.get(controller).displayBlockId());

        assertEquals(HATCH, north.get(add(controller, 1, 0, 1)).displayBlockId());
        assertEquals(HATCH, east.get(add(controller, -1, 0, 1)).displayBlockId());
        assertEquals(HATCH, south.get(add(controller, -1, 0, -1)).displayBlockId());
        assertEquals(HATCH, west.get(add(controller, 1, 0, -1)).displayBlockId());

        assertFalse("north and east must differ", north.keySet().equals(east.keySet()));
        assertFalse("south and west must differ", south.keySet().equals(west.keySet()));
    }

    @Test
    public void testLargeIndustrialPatternValidates() {
        MultiblockPattern industrial = industrialPattern();
        NodePos controller = new NodePos(100, 64, -50);
        index.registerStructure(controller, industrial, DirectionAxis.NORTH);

        assertInt("industrial position count", INDUSTRIAL_POSITIONS, industrial.positionCount());

        MultiblockValidationResult result =
                index.validate(controller, fullIndustrialWorld(controller)::get);

        assertTrue("industrial structure should be valid", result.valid());
        assertInt("matched positions", INDUSTRIAL_POSITIONS, result.matchedPositions().size());

        Optional<StructureIndex.BoundingBox> box = index.boundingBoxOf(controller);
        assertTrue("bounding box present", box.isPresent());
        assertEquals(new NodePos(100, 64, -50), box.get().min());
        assertEquals(new NodePos(116, 83, -47), box.get().max());
        assertInt("bounding box volume", INDUSTRIAL_POSITIONS, (int) box.get().volume());
    }

    @Test
    public void testFindAffectedControllersIgnoresOutsideChanges() {
        NodePos cabinetController = new NodePos(0, 64, 0);
        NodePos industrialController = new NodePos(100, 64, -50);
        index.registerStructure(cabinetController, cabinetPattern(), DirectionAxis.NORTH);
        index.registerStructure(industrialController, industrialPattern(), DirectionAxis.NORTH);

        assertTrue("block far away affects nothing",
                index.findAffectedControllers(new NodePos(9, 65, 0)).isEmpty());
        assertTrue("block below the cabinet affects nothing",
                index.findAffectedControllers(new NodePos(0, 63, 0)).isEmpty());
        assertTrue("block outside the industrial box affects nothing",
                index.findAffectedControllers(new NodePos(117, 64, -50)).isEmpty());

        Set<NodePos> cabinetHit = index.findAffectedControllers(new NodePos(0, 65, 0));
        assertInt("one affected controller", 1, cabinetHit.size());
        assertTrue("cabinet controller affected", cabinetHit.contains(cabinetController));

        Set<NodePos> industrialHit = index.findAffectedControllers(new NodePos(116, 83, -47));
        assertInt("one affected controller", 1, industrialHit.size());
        assertTrue("industrial controller affected", industrialHit.contains(industrialController));

        NodePos eastController = new NodePos(-100, 64, 50);
        index.registerStructure(eastController, industrialPattern(), DirectionAxis.EAST);
        Set<NodePos> eastHit = index.findAffectedControllers(new NodePos(-103, 83, 66));
        assertInt("east rotated bounding box hit", 1, eastHit.size());
        assertTrue("east controller affected", eastHit.contains(eastController));
        assertTrue("unrotated corner outside east box",
                index.findAffectedControllers(new NodePos(-84, 83, 53)).isEmpty());
    }

    @Test
    public void testPatternRejectsOversizedDimensions() {
        List<PatternRequirement> reqs = List.of(PatternRequirement.controller(ORIGIN, CONTROLLER));
        try {
            new MultiblockPattern("syscore:too_wide", 25, 1, 1, reqs);
            fail("Expected IllegalArgumentException for dimension > 24");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    @Test
    public void testUnregisterRemovesControllerFromIndex() {
        NodePos controller = new NodePos(0, 64, 0);
        index.registerStructure(controller, cabinetPattern(), DirectionAxis.NORTH);
        assertInt("one registered structure", 1, index.registeredCount());

        index.unregisterStructure(controller);

        assertInt("no registered structures", 0, index.registeredCount());
        assertTrue("no affected controllers", index.findAffectedControllers(new NodePos(0, 65, 0)).isEmpty());
        assertFalse("controller is not registered", index.isRegistered(controller));
    }

    @Test
    public void testMissingAndWrongBlockDiffing() {
        MultiblockPattern industrial = industrialPattern();
        NodePos controller = new NodePos(100, 64, -50);
        index.registerStructure(controller, industrial, DirectionAxis.NORTH);

        Map<NodePos, String> world = fullIndustrialWorld(controller);
        NodePos missingPos = add(controller, 5, 5, 2);
        NodePos wrongPos = add(controller, 9, 9, 3);
        world.remove(missingPos);
        world.put(wrongPos, WRONG_BLOCK);

        MultiblockValidationResult result = index.validate(controller, world::get);

        assertFalse("structure is incomplete", result.valid());
        assertInt("matched positions", INDUSTRIAL_POSITIONS - 2, result.matchedPositions().size());
        assertInt("missing positions", 1, result.missingPositions().size());
        assertInt("wrong positions", 1, result.wrongBlockPositions().size());
        assertEquals(CASING, result.missingPositions().get(missingPos));
        assertEquals(WRONG_BLOCK, result.wrongBlockPositions().get(wrongPos));
        assertInt("unresolved positions", 2, result.unresolvedPositions().size());
    }

    @Test
    public void testNextAutoBuildTargetIsBottomToTop() {
        MultiblockPattern industrial = industrialPattern();
        NodePos controller = new NodePos(100, 64, -50);
        index.registerStructure(controller, industrial, DirectionAxis.NORTH);

        Map<NodePos, String> world = new HashMap<>();
        world.put(controller, CONTROLLER);

        MultiblockValidationResult result = index.validate(controller, world::get);
        assertFalse("structure is incomplete", result.valid());
        assertInt("missing positions", INDUSTRIAL_POSITIONS - 1, result.missingPositions().size());

        Optional<NodePos> first = index.nextAutoBuildTarget(result);
        assertTrue("a build target exists", first.isPresent());
        assertEquals("first target is next to the controller",
                new NodePos(101, 64, -50), first.get());

        for (int z = 0; z < INDUSTRIAL_DEPTH; z++) {
            for (int x = 0; x < INDUSTRIAL_WIDTH; x++) {
                if (x == 0 && z == 0) {
                    continue;
                }
                world.put(add(controller, x, 0, z), CASING);
            }
        }

        result = index.validate(controller, world::get);
        assertEquals("bottom layer complete, next target moves up",
                new NodePos(100, 65, -50), index.nextAutoBuildTarget(result).orElseThrow());

        List<NodePos> order = index.autoBuildOrder(result);
        assertInt("remaining targets",
                INDUSTRIAL_POSITIONS - (INDUSTRIAL_WIDTH * INDUSTRIAL_DEPTH), order.size());
        assertEquals("order starts at the second layer", new NodePos(100, 65, -50), order.get(0));
        assertEquals("order advances along x first", new NodePos(101, 65, -50), order.get(1));
        assertEquals("order then advances along z",
                new NodePos(100, 65, -49), order.get(INDUSTRIAL_WIDTH));
        assertEquals("order finishes at top corner",
                new NodePos(116, 83, -47), order.get(order.size() - 1));
    }

    @Test
    public void testCompletedStructureHasNoBuildTarget() {
        MultiblockPattern cabinet = cabinetPattern();
        NodePos controller = new NodePos(4, 8, 4);
        index.registerStructure(controller, cabinet, DirectionAxis.SOUTH);

        Map<NodePos, String> world = new LinkedHashMap<>();
        world.put(controller, CONTROLLER);
        world.put(add(controller, 0, 1, 0), CASING);

        MultiblockValidationResult result = index.validate(controller, world::get);
        assertTrue("structure is valid", result.valid());
        assertFalse("nothing to build", index.nextAutoBuildTarget(result).isPresent());
        assertInt("empty build order", 0, index.autoBuildOrder(result).size());
    }

    @Test
    public void testRegistryStoresPatterns() {
        MultiblockRegistry registry = new MultiblockRegistry();
        MultiblockPattern cabinet = cabinetPattern();
        registry.register(cabinet);

        assertTrue("pattern is registered", registry.contains("syscore:cabinet_1x2"));
        assertEquals(cabinet, registry.requirePattern("syscore:cabinet_1x2"));
        assertInt("one pattern", 1, registry.size());

        registry.clear();
        assertInt("registry cleared", 0, registry.size());
    }
}
