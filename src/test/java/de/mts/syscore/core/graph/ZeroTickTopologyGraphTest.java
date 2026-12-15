package de.mts.syscore.core.graph;

import de.mts.syscore.SysCoreConstants;
import de.mts.syscore.core.api.DirectionAxis;
import de.mts.syscore.core.api.LockoutReason;
import de.mts.syscore.core.api.MachineState;
import de.mts.syscore.core.api.MediumType;
import de.mts.syscore.core.api.NodePos;
import de.mts.syscore.core.api.PortMode;
import de.mts.syscore.core.api.ProcessModifier;
import de.mts.syscore.core.graph.ZeroTickTopologyGraph.LayerKey;
import org.junit.Test;

import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link ZeroTickTopologyGraph} and pure-Java core API contracts.
 */
public class ZeroTickTopologyGraphTest {

    private static LayerKey at(int x, int y, int z, String layerId) {
        return new LayerKey(new NodePos(x, y, z), layerId);
    }

    private static ZeroTickTopologyGraph<String, String> newGraph() {
        return new ZeroTickTopologyGraph<>();
    }

    @Test
    public void addAndRemoveNodes() {
        ZeroTickTopologyGraph<String, String> graph = newGraph();
        LayerKey a = at(0, 0, 0, "power");

        assertTrue("unknown key must not resolve to a node", graph.getNode(a).isEmpty());
        assertEquals("a fresh graph has version 0", 0L, graph.getTopologyVersion());
        assertTrue("fresh graph has no components", graph.getConnectedComponents().isEmpty());

        graph.addNode(a, "Alpha");
        assertEquals("node payload must be stored", "Alpha", graph.getNode(a).orElseThrow());
        assertEquals("adding a node bumps the version", 1L, graph.getTopologyVersion());

        graph.addNode(a, "Beta");
        assertEquals("re-adding replaces the payload", "Beta", graph.getNode(a).orElseThrow());
        assertEquals("re-adding is not a structural mutation", 1L, graph.getTopologyVersion());

        graph.removeNode(a);
        assertTrue("removed node must not resolve", graph.getNode(a).isEmpty());
        assertEquals("removing a node bumps the version", 2L, graph.getTopologyVersion());

        graph.removeNode(a);
        assertEquals("removing an unknown node is silent", 2L, graph.getTopologyVersion());
        assertTrue("empty graph has no components", graph.getConnectedComponents().isEmpty());
    }

    @Test
    public void multiLayerKeysSharePositionWithoutInterference() {
        ZeroTickTopologyGraph<String, String> graph = newGraph();
        NodePos pos = new NodePos(4, 7, -2);
        LayerKey powerA = new LayerKey(pos, "power");
        LayerKey dataA = new LayerKey(pos, "data");
        LayerKey fluidA = new LayerKey(pos, "fluid");
        LayerKey powerB = new LayerKey(pos.offset(DirectionAxis.EAST), "power");

        graph.addNode(powerA, "PowerCable-A");
        graph.addNode(dataA, "Fiber-A");
        graph.addNode(fluidA, "Pipe-A");
        graph.addNode(powerB, "PowerCable-B");
        assertEquals("four nodes were added", 4L, graph.getTopologyVersion());

        assertEquals("PowerCable-A", graph.getNode(powerA).orElseThrow());
        assertEquals("Fiber-A", graph.getNode(dataA).orElseThrow());
        assertEquals("Pipe-A", graph.getNode(fluidA).orElseThrow());

        graph.connect(powerA, powerB, "400V-line");
        assertEquals("connect bumps the version", 5L, graph.getTopologyVersion());
        assertEquals(Set.of(powerB), graph.getNeighbors(powerA));
        assertEquals(Set.of(powerA), graph.getNeighbors(powerB));
        assertEquals("400V-line", graph.getEdge(powerB, powerA).orElseThrow());
        assertTrue("data layer at same NodePos stays isolated", graph.getNeighbors(dataA).isEmpty());
        assertTrue("fluid layer at same NodePos stays isolated", graph.getNeighbors(fluidA).isEmpty());
        assertTrue("no cross-layer edge exists", graph.getEdge(powerA, dataA).isEmpty());

        List<Set<LayerKey>> components = graph.getConnectedComponents();
        assertEquals("powerA+powerB, dataA, fluidA form 3 independent components", 3, components.size());
        assertTrue(components.contains(Set.of(powerA, powerB)));
        assertTrue(components.contains(Set.of(dataA)));
        assertTrue(components.contains(Set.of(fluidA)));

        graph.removeNode(dataA);
        assertTrue("power node survives removal of data layer at same NodePos", graph.getNode(powerA).isPresent());
        assertTrue("fluid node survives removal of data layer at same NodePos", graph.getNode(fluidA).isPresent());
        assertEquals("power link remains intact", Set.of(powerB), graph.getNeighbors(powerA));
    }

    @Test
    public void componentsMergeOnConnect() {
        ZeroTickTopologyGraph<String, String> graph = newGraph();
        LayerKey a = at(0, 0, 0, "power");
        LayerKey b = at(1, 0, 0, "power");
        LayerKey c = at(5, 0, 0, "power");
        graph.addNode(a, "A");
        graph.addNode(b, "B");
        graph.addNode(c, "C");

        assertEquals("three isolated nodes form three components", 3, graph.getConnectedComponents().size());

        graph.connect(a, b, "cable");
        assertEquals("connecting merges two components", 2, graph.getConnectedComponents().size());

        graph.connect(b, c, "cable");
        List<Set<LayerKey>> components = graph.getConnectedComponents();
        assertEquals("connecting the last node merges everything", 1, components.size());
        assertEquals(Set.of(a, b, c), components.get(0));
    }

    @Test
    public void componentsSplitOnNodeRemovalAndDisconnect() {
        ZeroTickTopologyGraph<String, String> graph = newGraph();
        LayerKey a = at(0, 0, 0, "power");
        LayerKey b = at(1, 0, 0, "power");
        LayerKey c = at(2, 0, 0, "power");
        LayerKey d = at(3, 0, 0, "power");
        graph.addNode(a, "A");
        graph.addNode(b, "B");
        graph.addNode(c, "C");
        graph.addNode(d, "D");
        graph.connect(a, b, "cable");
        graph.connect(b, c, "cable");
        graph.connect(c, d, "cable");
        assertEquals("chain starts as one component", 1, graph.getConnectedComponents().size());

        graph.removeNode(b);
        List<Set<LayerKey>> afterRemoval = graph.getConnectedComponents();
        assertEquals("removing middle node splits chain into two components", 2, afterRemoval.size());
        assertTrue(afterRemoval.contains(Set.of(a)));
        assertTrue(afterRemoval.contains(Set.of(c, d)));
        assertTrue("incident edges to removed node are cleaned up", graph.getNeighbors(a).isEmpty());
        assertEquals(Set.of(d), graph.getNeighbors(c));

        graph.disconnect(c, d);
        List<Set<LayerKey>> afterDisconnect = graph.getConnectedComponents();
        assertEquals("disconnecting splits remaining pair", 3, afterDisconnect.size());
        assertTrue(afterDisconnect.contains(Set.of(a)));
        assertTrue(afterDisconnect.contains(Set.of(c)));
        assertTrue(afterDisconnect.contains(Set.of(d)));
    }

    @Test
    public void componentsAreCachedUntilStructuralMutation() {
        ZeroTickTopologyGraph<String, String> graph = newGraph();
        LayerKey a = at(0, 0, 0, "power");
        LayerKey b = at(1, 0, 0, "power");
        LayerKey c = at(2, 0, 0, "power");
        graph.addNode(a, "A");
        graph.addNode(b, "B");
        graph.addNode(c, "C");
        graph.connect(a, b, "cable");

        List<Set<LayerKey>> first = graph.getConnectedComponents();
        assertSame("unchanged graph reuses cached component list", first, graph.getConnectedComponents());

        // Non-structural operations and read paths must preserve cached instance
        graph.getNode(a);
        assertSame("neighbor view is reused without allocation", graph.getNeighbors(a), graph.getNeighbors(a));
        graph.getEdge(a, b);
        graph.getTopologyVersion();
        graph.addNode(a, "A-updated");
        graph.connect(a, b, "cable-updated");
        graph.disconnect(a, c);
        graph.removeNode(at(99, 99, 99, "power"));
        assertSame("non-structural calls never invalidate component cache", first, graph.getConnectedComponents());

        graph.addNode(at(3, 0, 0, "power"), "D");
        List<Set<LayerKey>> second = graph.getConnectedComponents();
        assertNotSame("structural mutation invalidates component cache", first, second);
        assertEquals(3, second.size());
        assertSame("recomputed component list is cached again", second, graph.getConnectedComponents());
    }

    @Test
    public void listenersFireOnlyOnStructuralMutation() {
        ZeroTickTopologyGraph<String, String> graph = newGraph();
        int[] notifications = {0};
        graph.addTopologyListener(() -> notifications[0]++);

        LayerKey a = at(0, 0, 0, "power");
        LayerKey b = at(1, 0, 0, "power");

        graph.addNode(a, "A");
        assertEquals("addNode notifies once", 1, notifications[0]);
        graph.addNode(a, "A-v2");
        assertEquals("re-adding an existing node stays silent", 1, notifications[0]);

        graph.addNode(b, "B");
        assertEquals("second addNode notifies once", 2, notifications[0]);

        graph.getNode(a);
        graph.getNeighbors(a);
        graph.getEdge(a, b);
        graph.getConnectedComponents();
        graph.getTopologyVersion();
        assertEquals("read paths never notify", 2, notifications[0]);

        graph.connect(a, b, "cable");
        assertEquals("connect notifies once", 3, notifications[0]);
        graph.connect(a, b, "cable-v2");
        assertEquals("overwriting edge data stays silent", 3, notifications[0]);
        assertEquals("cable-v2", graph.getEdge(a, b).orElseThrow());

        graph.disconnect(a, b);
        assertEquals("disconnect notifies once", 4, notifications[0]);
        graph.disconnect(a, b);
        assertEquals("disconnecting a missing edge stays silent", 4, notifications[0]);

        graph.removeNode(a);
        assertEquals("removeNode notifies once", 5, notifications[0]);
        graph.removeNode(a);
        assertEquals("removing an unknown node stays silent", 5, notifications[0]);

        assertEquals("version matches exact structural mutation count", 5L, graph.getTopologyVersion());
    }

    @Test
    public void listenerRegistrationDuringNotificationIsSafe() {
        ZeroTickTopologyGraph<String, String> graph = newGraph();
        int[] first = {0};
        int[] second = {0};
        LayerKey a = at(0, 0, 0, "power");
        LayerKey b = at(1, 0, 0, "power");

        graph.addTopologyListener(() -> {
            first[0]++;
            graph.addTopologyListener(() -> second[0]++);
        });

        graph.addNode(a, "A");
        assertEquals(1, first[0]);
        assertEquals(0, second[0]);

        graph.addNode(b, "B");
        assertEquals(2, first[0]);
        assertEquals(1, second[0]);
    }

    @Test
    public void invalidMutationsAreRejected() {
        ZeroTickTopologyGraph<String, String> graph = newGraph();
        LayerKey a = at(0, 0, 0, "power");
        LayerKey b = at(1, 0, 0, "power");
        graph.addNode(a, "A");

        assertThrows(IllegalArgumentException.class, () -> graph.connect(a, b, "cable"));
        assertThrows(IllegalArgumentException.class, () -> graph.connect(a, a, "loop"));
        assertEquals(1L, graph.getTopologyVersion());
        assertTrue(graph.getNode(a).isPresent());
        assertFalse(graph.getConnectedComponents().isEmpty());
    }

    @Test
    public void coreApiContractsAndConstantsBehaveAsSpecified() {
        assertEquals("syscore", SysCoreConstants.MOD_ID);
        assertEquals(400.0, SysCoreConstants.NOMINAL_VOLTAGE_V, 0.0);
        assertEquals(50.0, SysCoreConstants.NOMINAL_FREQUENCY_HZ, 0.0);
        assertEquals(0.5, SysCoreConstants.SYNC_TOLERANCE_HZ, 0.0);
        assertEquals(63.0, SysCoreConstants.CORE_CABLE_MAX_AMPS, 0.0);
        assertEquals(1000.0, SysCoreConstants.CORE_DATA_BANDWIDTH_MBPS, 0.0);
        assertEquals(4000.0, SysCoreConstants.CORE_SWITCH_BACKPLANE_MBPS, 0.0);
        assertEquals(1000, SysCoreConstants.CORE_FLUID_FLOW_MB_PER_TICK);

        NodePos origin = new NodePos(10, 20, -5);
        for (DirectionAxis axis : DirectionAxis.values()) {
            assertEquals(axis, axis.opposite().opposite());
            NodePos stepped = origin.offset(axis);
            assertEquals(1, origin.manhattanDistance(stepped));
            assertEquals(origin, stepped.offset(axis.opposite()));
        }
        assertEquals(new NodePos(10, 20, -6), origin.offset(DirectionAxis.NORTH));
        assertEquals(new NodePos(10, 20, -4), origin.offset(DirectionAxis.SOUTH));
        assertEquals(new NodePos(9, 20, -5), origin.offset(DirectionAxis.WEST));
        assertEquals(new NodePos(11, 20, -5), origin.offset(DirectionAxis.EAST));
        assertEquals(new NodePos(10, 19, -5), origin.offset(DirectionAxis.DOWN));
        assertEquals(new NodePos(10, 21, -5), origin.offset(DirectionAxis.UP));

        assertEquals(1.0, ProcessModifier.IDENTITY.speedMultiplier(), 0.0);
        assertEquals(1.0, ProcessModifier.IDENTITY.energyMultiplier(), 0.0);
        assertThrows(IllegalArgumentException.class, () -> new ProcessModifier(0.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new ProcessModifier(-1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new ProcessModifier(1.0, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new ProcessModifier(1.0, Double.NaN));

        assertEquals(4, PortMode.values().length);
        assertEquals(4, MediumType.values().length);
        assertEquals(12, LockoutReason.values().length);
        assertEquals(4, MachineState.values().length);
    }
}
