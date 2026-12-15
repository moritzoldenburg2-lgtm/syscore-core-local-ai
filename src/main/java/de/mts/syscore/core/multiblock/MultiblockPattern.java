package de.mts.syscore.core.multiblock;

import de.mts.syscore.core.api.DirectionAxis;
import de.mts.syscore.core.api.NodePos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable definition of a multiblock structure.
 * <p>
 * Patterns are pure data: they describe the local voxel layout relative to the controller
 * and can be resolved into world positions for any horizontal facing. Dimensions are limited
 * to {@value #MAX_DIMENSION} per axis which comfortably covers 1x2 cabinets as well as
 * 17x20x16 industrial multiblocks.
 */
public class MultiblockPattern {

    /** Maximum supported size on any single axis. */
    public static final int MAX_DIMENSION = 24;

    private final String patternId;
    private final int widthX;
    private final int heightY;
    private final int depthZ;
    private final List<PatternRequirement> requirements;
    private final PatternRequirement controllerRequirement;

    /**
     * @param patternId      stable identifier, e.g. {@code syscore:cabinet_1x2}
     * @param widthX         nominal width along the local x axis
     * @param heightY        nominal height along the local y axis
     * @param depthZ         nominal depth along the local z axis
     * @param requirements   all voxel requirements, exactly one of them must be the controller
     */
    public MultiblockPattern(String patternId,
                             int widthX,
                             int heightY,
                             int depthZ,
                             List<PatternRequirement> requirements) {
        if (patternId == null || patternId.isBlank()) {
            throw new IllegalArgumentException("patternId must not be blank");
        }
        validateDimension("widthX", widthX);
        validateDimension("heightY", heightY);
        validateDimension("depthZ", depthZ);
        if (requirements == null || requirements.isEmpty()) {
            throw new IllegalArgumentException("Pattern " + patternId + " requires at least one requirement");
        }

        List<PatternRequirement> copy = new ArrayList<>(requirements.size());
        Set<NodePos> seenOffsets = new HashSet<>(requirements.size());
        PatternRequirement controller = null;
        for (PatternRequirement requirement : requirements) {
            Objects.requireNonNull(requirement, "requirements must not contain null");
            if (!seenOffsets.add(requirement.relativeOffset())) {
                throw new IllegalArgumentException("Pattern " + patternId
                        + " defines duplicate requirement at offset " + requirement.relativeOffset());
            }
            if (requirement.isController()) {
                if (controller != null) {
                    throw new IllegalArgumentException(
                            "Pattern " + patternId + " defines more than one controller requirement");
                }
                controller = requirement;
            }
            copy.add(requirement);
        }

        this.patternId = patternId.trim();
        this.widthX = widthX;
        this.heightY = heightY;
        this.depthZ = depthZ;
        this.requirements = Collections.unmodifiableList(copy);
        this.controllerRequirement = controller;
    }

    private static void validateDimension(String name, int value) {
        if (value < 1 || value > MAX_DIMENSION) {
            throw new IllegalArgumentException(
                    name + " must be between 1 and " + MAX_DIMENSION + " but was " + value);
        }
    }

    /**
     * @return the stable pattern identifier
     */
    public String patternId() {
        return patternId;
    }

    public String getPatternId() {
        return patternId;
    }

    /**
     * @return nominal width along the local x axis
     */
    public int widthX() {
        return widthX;
    }

    public int getWidthX() {
        return widthX;
    }

    /**
     * @return nominal height along the local y axis
     */
    public int heightY() {
        return heightY;
    }

    public int getHeightY() {
        return heightY;
    }

    /**
     * @return nominal depth along the local z axis
     */
    public int depthZ() {
        return depthZ;
    }

    public int getDepthZ() {
        return depthZ;
    }

    /**
     * @return all requirements in registration order
     */
    public List<PatternRequirement> requirements() {
        return requirements;
    }

    public List<PatternRequirement> getRequirements() {
        return requirements;
    }

    /**
     * @return the single controller requirement of this pattern, or {@code null} if none flagged
     */
    public PatternRequirement controllerRequirement() {
        return controllerRequirement;
    }

    /**
     * @return the local offset of the controller inside the pattern
     */
    public NodePos controllerOffset() {
        return controllerRequirement == null ? new NodePos(0, 0, 0) : controllerRequirement.relativeOffset();
    }

    /**
     * @return number of voxels described by this pattern
     */
    public int positionCount() {
        return requirements.size();
    }

    /**
     * Rotates a local offset into world space for the given facing.
     * <p>
     * Local space is defined as: {@code +x} right of the viewer, {@code +y} up, {@code +z}
     * behind the viewer. {@link DirectionAxis#NORTH} is the identity rotation.
     *
     * @param offset local offset
     * @param facing facing of the controller
     * @return the rotated offset
     */
    public static NodePos rotate(NodePos offset, DirectionAxis facing) {
        Objects.requireNonNull(offset, "offset");
        DirectionAxis axis = facing == null ? DirectionAxis.NORTH : facing;
        int x = offset.x();
        int y = offset.y();
        int z = offset.z();
        switch (axis) {
            case NORTH:
                return new NodePos(x, y, z);
            case SOUTH:
                return new NodePos(-x, y, -z);
            case EAST:
                return new NodePos(-z, y, x);
            case WEST:
                return new NodePos(z, y, -x);
            default:
                throw new IllegalArgumentException("Vertical facings are not supported for multiblocks: " + axis);
        }
    }

    /**
     * Resolves every requirement into an absolute world position.
     *
     * @param controllerPos world position of the controller block
     * @param facing        facing of the controller
     * @return world position to requirement, insertion ordered
     */
    public Map<NodePos, PatternRequirement> resolveWorldPositions(NodePos controllerPos, DirectionAxis facing) {
        Objects.requireNonNull(controllerPos, "controllerPos");
        Map<NodePos, PatternRequirement> resolved = new LinkedHashMap<>(requirements.size());
        for (PatternRequirement requirement : requirements) {
            NodePos rotated = rotate(requirement.relativeOffset(), facing);
            NodePos worldPos = new NodePos(
                    controllerPos.x() + rotated.x(),
                    controllerPos.y() + rotated.y(),
                    controllerPos.z() + rotated.z());
            resolved.put(worldPos, requirement);
        }
        return resolved;
    }

    /**
     * @param controllerPos world position of the controller block
     * @param facing        facing of the controller
     * @return all world positions of this pattern
     */
    public List<NodePos> resolveWorldPositionsList(NodePos controllerPos, DirectionAxis facing) {
        return new ArrayList<>(resolveWorldPositions(controllerPos, facing).keySet());
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MultiblockPattern)) {
            return false;
        }
        MultiblockPattern that = (MultiblockPattern) other;
        return widthX == that.widthX
                && heightY == that.heightY
                && depthZ == that.depthZ
                && patternId.equals(that.patternId)
                && requirements.equals(that.requirements);
    }

    @Override
    public int hashCode() {
        return Objects.hash(patternId, widthX, heightY, depthZ, requirements);
    }

    @Override
    public String toString() {
        return "MultiblockPattern[" + patternId + " " + widthX + "x" + heightY + "x" + depthZ
                + ", positions=" + requirements.size() + "]";
    }
}
