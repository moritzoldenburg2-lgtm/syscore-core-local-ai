package de.mts.syscore.core.multiblock;

import de.mts.syscore.core.api.DirectionAxis;
import de.mts.syscore.core.api.NodePos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Spatial index over all formed or watched multiblock controllers.
 * <p>
 * Every registered controller stores the axis aligned bounding box of its pattern. A block
 * change can therefore be resolved to the affected controllers with a cheap box test - no
 * tick polling and no world scanning is required.
 */
public class StructureIndex {

    /**
     * Deterministic auto build order: bottom to top (y), then back to front (z), then left to right (x).
     */
    private static final Comparator<NodePos> AUTO_BUILD_ORDER =
            Comparator.comparingInt(NodePos::y).thenComparingInt(NodePos::z).thenComparingInt(NodePos::x);

    private final Map<NodePos, StructureEntry> structures = new LinkedHashMap<>();

    /**
     * Registers or replaces the structure of the controller at the given position.
     *
     * @param controllerPos world position of the controller block
     * @param pattern       pattern definition
     * @param facing        facing of the controller
     */
    public void registerStructure(NodePos controllerPos, MultiblockPattern pattern, DirectionAxis facing) {
        Objects.requireNonNull(controllerPos, "controllerPos");
        Objects.requireNonNull(pattern, "pattern");
        DirectionAxis axis = facing == null ? DirectionAxis.NORTH : facing;
        if (axis == DirectionAxis.UP || axis == DirectionAxis.DOWN) {
            throw new IllegalArgumentException("Vertical facings are not supported: " + axis);
        }
        NodePos[] bounds = computeBounds(pattern, controllerPos, axis);
        structures.put(controllerPos, new StructureEntry(pattern, axis, bounds[0], bounds[1]));
    }

    /**
     * Removes a controller from the index.
     *
     * @param controllerPos world position of the controller block
     */
    public void unregisterStructure(NodePos controllerPos) {
        if (controllerPos != null) {
            structures.remove(controllerPos);
        }
    }

    /**
     * @param controllerPos world position of the controller block
     * @return {@code true} if a structure is registered for that controller
     */
    public boolean isRegistered(NodePos controllerPos) {
        return controllerPos != null && structures.containsKey(controllerPos);
    }

    /**
     * @param controllerPos world position of the controller block
     * @return the registered pattern, if any
     */
    public Optional<MultiblockPattern> patternOf(NodePos controllerPos) {
        StructureEntry entry = controllerPos == null ? null : structures.get(controllerPos);
        return entry == null ? Optional.empty() : Optional.of(entry.pattern());
    }

    /**
     * @param controllerPos world position of the controller block
     * @return the registered facing, if any
     */
    public Optional<DirectionAxis> facingOf(NodePos controllerPos) {
        StructureEntry entry = controllerPos == null ? null : structures.get(controllerPos);
        return entry == null ? Optional.empty() : Optional.of(entry.facing());
    }

    /**
     * @param controllerPos world position of the controller block
     * @return the bounding box of the registered structure, if any
     */
    public Optional<BoundingBox> boundingBoxOf(NodePos controllerPos) {
        StructureEntry entry = controllerPos == null ? null : structures.get(controllerPos);
        return entry == null ? Optional.empty() : Optional.of(new BoundingBox(entry.min(), entry.max()));
    }

    /**
     * Returns every controller whose bounding box contains the changed block.
     *
     * @param changedBlockPos world position of the changed block
     * @return affected controller positions, never {@code null}
     */
    public Set<NodePos> findAffectedControllers(NodePos changedBlockPos) {
        Set<NodePos> affected = new LinkedHashSet<>();
        if (changedBlockPos == null) {
            return affected;
        }
        for (Map.Entry<NodePos, StructureEntry> entry : structures.entrySet()) {
            if (entry.getValue().contains(changedBlockPos)) {
                affected.add(entry.getKey());
            }
        }
        return affected;
    }

    /**
     * Validates the structure of the given controller against the world.
     *
     * @param controllerPos    world position of the controller block
     * @param worldBlockLookup resolves a world position to a block id, {@code null} means "air"
     * @return the validation result used by AR vision and auto build
     */
    public MultiblockValidationResult validate(NodePos controllerPos, Function<NodePos, String> worldBlockLookup) {
        Objects.requireNonNull(controllerPos, "controllerPos");
        Objects.requireNonNull(worldBlockLookup, "worldBlockLookup");
        StructureEntry entry = structures.get(controllerPos);
        if (entry == null) {
            throw new IllegalArgumentException("No structure registered for controller at " + controllerPos);
        }

        Set<NodePos> matched = new LinkedHashSet<>();
        Map<NodePos, String> missing = new LinkedHashMap<>();
        Map<NodePos, String> wrong = new LinkedHashMap<>();

        for (Map.Entry<NodePos, PatternRequirement> resolved
                : entry.pattern().resolveWorldPositions(controllerPos, entry.facing()).entrySet()) {
            NodePos worldPos = resolved.getKey();
            PatternRequirement requirement = resolved.getValue();
            String found = worldBlockLookup.apply(worldPos);
            if (found != null && !found.isBlank() && requirement.accepts(found)) {
                matched.add(worldPos);
            } else if (isAirOrEmpty(found)) {
                missing.put(worldPos, requirement.displayBlockId());
            } else {
                wrong.put(worldPos, found.trim());
            }
        }

        return new MultiblockValidationResult(missing.isEmpty() && wrong.isEmpty(), matched, missing, wrong);
    }

    /**
     * Computes the full deterministic auto build order for the given validation result.
     *
     * @param result validation result
     * @return missing positions sorted bottom to top, then z, then x
     */
    public List<NodePos> autoBuildOrder(MultiblockValidationResult result) {
        if (result == null) {
            return List.of();
        }
        List<NodePos> targets = new ArrayList<>(result.missingPositions().keySet());
        targets.sort(AUTO_BUILD_ORDER);
        return Collections.unmodifiableList(targets);
    }

    /**
     * @param result validation result
     * @return the next position the auto builder has to place, if any
     */
    public Optional<NodePos> nextAutoBuildTarget(MultiblockValidationResult result) {
        List<NodePos> order = autoBuildOrder(result);
        return order.isEmpty() ? Optional.empty() : Optional.of(order.get(0));
    }

    /**
     * @return number of registered controllers
     */
    public int registeredCount() {
        return structures.size();
    }

    /**
     * @return all registered controller positions
     */
    public Set<NodePos> registeredControllers() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(structures.keySet()));
    }

    /**
     * @return all registered structures
     */
    public Collection<StructureEntry> entries() {
        return Collections.unmodifiableCollection(new ArrayList<>(structures.values()));
    }

    /**
     * Removes all registered structures.
     */
    public void clear() {
        structures.clear();
    }

    private static boolean isAirOrEmpty(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return true;
        }
        String trimmed = blockId.trim();
        return "minecraft:air".equals(trimmed)
                || "minecraft:cave_air".equals(trimmed)
                || "minecraft:void_air".equals(trimmed)
                || "air".equals(trimmed);
    }

    private static boolean containsPosition(NodePos min, NodePos max, NodePos pos) {
        return pos != null
                && pos.x() >= min.x() && pos.x() <= max.x()
                && pos.y() >= min.y() && pos.y() <= max.y()
                && pos.z() >= min.z() && pos.z() <= max.z();
    }

    private static NodePos[] computeBounds(MultiblockPattern pattern, NodePos controllerPos, DirectionAxis facing) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (NodePos pos : pattern.resolveWorldPositions(controllerPos, facing).keySet()) {
            minX = Math.min(minX, pos.x());
            minY = Math.min(minY, pos.y());
            minZ = Math.min(minZ, pos.z());
            maxX = Math.max(maxX, pos.x());
            maxY = Math.max(maxY, pos.y());
            maxZ = Math.max(maxZ, pos.z());
        }
        return new NodePos[]{new NodePos(minX, minY, minZ), new NodePos(maxX, maxY, maxZ)};
    }

    /**
     * Immutable axis aligned bounding box.
     *
     * @param min minimum corner, inclusive
     * @param max maximum corner, inclusive
     */
    public record BoundingBox(NodePos min, NodePos max) {

        public BoundingBox {
            Objects.requireNonNull(min, "min");
            Objects.requireNonNull(max, "max");
        }

        /**
         * @param pos position to test
         * @return {@code true} if the box contains the position (inclusive)
         */
        public boolean contains(NodePos pos) {
            return containsPosition(min, max, pos);
        }

        /**
         * @return number of voxels inside this box
         */
        public long volume() {
            return (long) (max.x() - min.x() + 1)
                    * (max.y() - min.y() + 1)
                    * (max.z() - min.z() + 1);
        }
    }

    /**
     * A registered controller together with its pattern, facing and bounding box.
     *
     * @param pattern pattern definition
     * @param facing  facing of the controller
     * @param min     minimum corner of the bounding box
     * @param max     maximum corner of the bounding box
     */
    public record StructureEntry(MultiblockPattern pattern, DirectionAxis facing, NodePos min, NodePos max) {

        public StructureEntry {
            Objects.requireNonNull(pattern, "pattern");
            Objects.requireNonNull(facing, "facing");
            Objects.requireNonNull(min, "min");
            Objects.requireNonNull(max, "max");
        }

        /**
         * @param pos position to test
         * @return {@code true} if the structure bounding box contains the position
         */
        public boolean contains(NodePos pos) {
            return containsPosition(min, max, pos);
        }
    }
}
