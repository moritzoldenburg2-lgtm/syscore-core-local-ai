package de.mts.syscore.core.graph;

import de.mts.syscore.core.api.NodePos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Generic, zero-tick capable topology graph for SysCore networks.
 *
 * <p><b>Design goals</b></p>
 * <ul>
 *     <li><b>Multi layer:</b> every node is addressed by a {@link LayerKey}, a physical
 *     {@link NodePos} combined with a logical layer id. Several independent networks (power, data,
 *     fluid, future cable trays) may therefore coexist at the very same block position.</li>
 *     <li><b>Zero polling:</b> connected components are computed lazily and cached. The cache is
 *     invalidated <em>only</em> by structural mutations, so reading components every tick costs a
 *     single field read.</li>
 *     <li><b>Allocation discipline:</b> read paths ({@link #getNode}, {@link #getNeighbors},
 *     {@link #getEdge}, {@link #getConnectedComponents}, {@link #getTopologyVersion}) do not
 *     allocate beyond the returned {@link Optional} wrappers. Neighbor sets are handed out as
 *     cached unmodifiable views.</li>
 *     <li><b>Change signalling:</b> the topology version and all registered listeners react to
 *     structural mutations exclusively. Idempotent calls (removing an unknown node, disconnecting a
 *     missing edge, re-adding an existing node, overwriting existing edge data) are silent.</li>
 * </ul>
 *
 * <p><b>Threading:</b> this graph is <em>not</em> synchronized. It is designed for single threaded
 * access from the server tick thread.</p>
 *
 * @param <N> node payload type (for example a cable, machine or relay instance)
 * @param <E> edge payload type (for example link properties or a medium descriptor)
 */
public class ZeroTickTopologyGraph<N, E> {

    /**
     * Identifies a node uniquely: a physical block position plus the logical layer it belongs to.
     *
     * @param pos     physical position, must not be {@code null}
     * @param layerId logical layer identifier (for example {@code "power"}, {@code "data"}), must not be {@code null}
     */
    public record LayerKey(NodePos pos, String layerId) {

        public LayerKey {
            Objects.requireNonNull(pos, "pos");
            Objects.requireNonNull(layerId, "layerId");
        }
    }

    private final Map<LayerKey, N> nodes = new HashMap<>();
    private final Map<LayerKey, Map<LayerKey, E>> adjacency = new HashMap<>();
    private final Map<LayerKey, Set<LayerKey>> neighborViews = new HashMap<>();
    private final List<Runnable> listeners = new ArrayList<>(4);

    private long topologyVersion;
    private List<Set<LayerKey>> cachedComponents = List.of();

    /**
     * Adds a node to the graph.
     *
     * <p>If the key already exists the payload is replaced silently: replacing a payload is not a
     * structural change, therefore neither the topology version nor any listener reacts.</p>
     *
     * @param key  layer key of the new node, must not be {@code null}
     * @param node payload attached to the node, must not be {@code null}
     */
    public void addNode(LayerKey key, N node) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(node, "node");
        if (nodes.containsKey(key)) {
            nodes.put(key, node);
            return;
        }
        nodes.put(key, node);
        Map<LayerKey, E> adj = new HashMap<>();
        adjacency.put(key, adj);
        neighborViews.put(key, Collections.unmodifiableSet(adj.keySet()));
        invalidate();
    }

    /**
     * Removes a node together with all of its incident edges. Unknown keys are ignored.
     *
     * @param key layer key of the node to remove, must not be {@code null}
     */
    public void removeNode(LayerKey key) {
        Objects.requireNonNull(key, "key");
        if (!nodes.containsKey(key)) {
            return;
        }
        Map<LayerKey, E> neighbors = adjacency.remove(key);
        neighborViews.remove(key);
        nodes.remove(key);
        if (neighbors != null) {
            for (LayerKey other : neighbors.keySet()) {
                Map<LayerKey, E> otherNeighbors = adjacency.get(other);
                if (otherNeighbors != null) {
                    otherNeighbors.remove(key);
                }
            }
        }
        invalidate();
    }

    /**
     * Creates or updates an undirected edge between two existing nodes.
     *
     * <p>Re-connecting an already connected pair only overwrites the edge payload and is therefore
     * not reported as a structural mutation.</p>
     *
     * @param a        first endpoint, must be a known node
     * @param b        second endpoint, must be a known node and must differ from {@code a}
     * @param edgeData payload stored for both directions
     * @throws IllegalArgumentException if an endpoint is unknown or both endpoints are identical
     */
    public void connect(LayerKey a, LayerKey b, E edgeData) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        requireNode(a, "a");
        requireNode(b, "b");
        if (a.equals(b)) {
            throw new IllegalArgumentException("Self loops are not supported: " + a);
        }
        Map<LayerKey, E> neighborsA = adjacency.computeIfAbsent(a, k -> new HashMap<>());
        Map<LayerKey, E> neighborsB = adjacency.computeIfAbsent(b, k -> new HashMap<>());
        boolean structural = !neighborsA.containsKey(b);
        neighborsA.put(b, edgeData);
        neighborsB.put(a, edgeData);
        if (structural) {
            invalidate();
        }
    }

    /**
     * Removes the edge between two nodes. Missing edges are ignored.
     *
     * @param a first endpoint
     * @param b second endpoint
     */
    public void disconnect(LayerKey a, LayerKey b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Map<LayerKey, E> neighborsA = adjacency.get(a);
        if (neighborsA == null || !neighborsA.containsKey(b)) {
            return;
        }
        neighborsA.remove(b);
        Map<LayerKey, E> neighborsB = adjacency.get(b);
        if (neighborsB != null) {
            neighborsB.remove(a);
        }
        invalidate();
    }

    /**
     * Returns the payload of the node stored under the given key.
     *
     * @param key layer key to look up
     * @return the payload, or empty if no node is registered under that key
     */
    public Optional<N> getNode(LayerKey key) {
        Objects.requireNonNull(key, "key");
        return Optional.ofNullable(nodes.get(key));
    }

    /**
     * Returns an unmodifiable, live view of all directly connected nodes.
     *
     * <p>The view is pre-allocated once per registered node, so queries never allocate.</p>
     *
     * @param key layer key of the node, must not be {@code null}
     * @return neighbor set, empty (and shared) if the node is unknown or isolated
     */
    public Set<LayerKey> getNeighbors(LayerKey key) {
        Objects.requireNonNull(key, "key");
        return neighborViews.getOrDefault(key, Set.of());
    }

    /**
     * Returns the edge payload between two nodes. The query is symmetric.
     *
     * @param a first endpoint, must not be {@code null}
     * @param b second endpoint, must not be {@code null}
     * @return the edge payload, or empty if no edge exists
     */
    public Optional<E> getEdge(LayerKey a, LayerKey b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Map<LayerKey, E> neighbors = adjacency.get(a);
        return neighbors == null ? Optional.empty() : Optional.ofNullable(neighbors.get(b));
    }

    /**
     * Returns the cached connected components of the graph.
     *
     * <p>The computation runs at most once per structural mutation. Repeated calls return the very
     * same immutable list instance, which makes this safe to call every tick.</p>
     *
     * @return immutable list of immutable node sets; component and element order are not defined
     */
    public List<Set<LayerKey>> getConnectedComponents() {
        List<Set<LayerKey>> components = cachedComponents;
        if (components == null) {
            components = computeConnectedComponents();
            cachedComponents = components;
        }
        return components;
    }

    /**
     * Returns the current topology version. It increases by exactly one per structural mutation.
     *
     * @return monotonic version counter
     */
    public long getTopologyVersion() {
        return topologyVersion;
    }

    /**
     * Registers a listener that is invoked after every structural mutation.
     *
     * <p>Listeners are notified from a snapshot of the registration list, so registering or
     * unregistering listeners while a notification is in progress is safe. A listener registered
     * during a notification is not invoked for that same mutation.</p>
     *
     * @param listener callback, must not be {@code null}
     */
    public void addTopologyListener(Runnable listener) {
        Objects.requireNonNull(listener, "listener");
        listeners.add(listener);
    }

    private void requireNode(LayerKey key, String parameter) {
        if (!nodes.containsKey(key)) {
            throw new IllegalArgumentException("Unknown " + parameter + " in topology graph: " + key);
        }
    }

    private void invalidate() {
        cachedComponents = null;
        topologyVersion++;
        int size = listeners.size();
        for (int i = 0; i < size; i++) {
            listeners.get(i).run();
        }
    }

    private List<Set<LayerKey>> computeConnectedComponents() {
        if (nodes.isEmpty()) {
            return List.of();
        }
        List<Set<LayerKey>> components = new ArrayList<>();
        Set<LayerKey> visited = new HashSet<>();
        Deque<LayerKey> stack = new ArrayDeque<>();
        for (LayerKey start : nodes.keySet()) {
            if (!visited.add(start)) {
                continue;
            }
            Set<LayerKey> component = new HashSet<>();
            stack.push(start);
            while (!stack.isEmpty()) {
                LayerKey current = stack.pop();
                component.add(current);
                Map<LayerKey, E> neighbors = adjacency.get(current);
                if (neighbors != null) {
                    for (LayerKey next : neighbors.keySet()) {
                        if (visited.add(next)) {
                            stack.push(next);
                        }
                    }
                }
            }
            components.add(Set.copyOf(component));
        }
        return List.copyOf(components);
    }
}
