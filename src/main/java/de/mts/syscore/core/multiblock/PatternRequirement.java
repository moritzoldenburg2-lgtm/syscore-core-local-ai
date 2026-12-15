package de.mts.syscore.core.multiblock;

import de.mts.syscore.core.api.DirectionAxis;
import de.mts.syscore.core.api.NodePos;
import de.mts.syscore.core.api.PortMode;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * A single voxel requirement of a {@link MultiblockPattern}.
 *
 * @param relativeOffset   offset relative to the controller position, in the local pattern space
 * @param acceptedBlockIds every block id that satisfies this requirement
 * @param displayBlockId   canonical block id used for AR overlays and auto build hints
 * @param isController     {@code true} for exactly one requirement per pattern
 * @param isHatch          {@code true} for ports such as energy or fluid hatches
 * @param defaultPorts     optional default port modes per facing
 */
public record PatternRequirement(NodePos relativeOffset,
                                 Set<String> acceptedBlockIds,
                                 String displayBlockId,
                                 boolean isController,
                                 boolean isHatch,
                                 Map<DirectionAxis, PortMode> defaultPorts) {

    public PatternRequirement {
        Objects.requireNonNull(relativeOffset, "relativeOffset");
        Set<String> normalizedAccepted = new LinkedHashSet<>();
        if (acceptedBlockIds != null) {
            for (String blockId : acceptedBlockIds) {
                if (blockId != null && !blockId.isBlank()) {
                    normalizedAccepted.add(blockId.trim());
                }
            }
        }
        String normalizedDisplay = displayBlockId == null ? "" : displayBlockId.trim();
        if (normalizedAccepted.isEmpty() && normalizedDisplay.isEmpty()) {
            throw new IllegalArgumentException("PatternRequirement needs at least one accepted block id");
        }
        if (normalizedAccepted.isEmpty()) {
            normalizedAccepted.add(normalizedDisplay);
        }
        if (normalizedDisplay.isEmpty()) {
            normalizedDisplay = normalizedAccepted.iterator().next();
        }
        acceptedBlockIds = Collections.unmodifiableSet(normalizedAccepted);
        displayBlockId = normalizedDisplay;
        if (defaultPorts == null || defaultPorts.isEmpty()) {
            defaultPorts = Map.of();
        } else {
            EnumMap<DirectionAxis, PortMode> copy = new EnumMap<>(DirectionAxis.class);
            for (Map.Entry<DirectionAxis, PortMode> entry : defaultPorts.entrySet()) {
                Objects.requireNonNull(entry.getKey(), "defaultPorts key");
                Objects.requireNonNull(entry.getValue(), "defaultPorts value");
                copy.put(entry.getKey(), entry.getValue());
            }
            defaultPorts = Collections.unmodifiableMap(copy);
        }
    }

    /**
     * Convenience factory for a plain casing requirement.
     *
     * @param relativeOffset offset relative to the controller
     * @param blockId        accepted block id
     * @return a new non controller requirement
     */
    public static PatternRequirement casing(NodePos relativeOffset, String blockId) {
        return new PatternRequirement(relativeOffset, Set.of(blockId), blockId, false, false, Map.of());
    }

    /**
     * Convenience factory for a controller requirement.
     *
     * @param relativeOffset offset relative to the controller, usually {@code (0, 0, 0)}
     * @param blockId        accepted block id
     * @return a new controller requirement
     */
    public static PatternRequirement controller(NodePos relativeOffset, String blockId) {
        return new PatternRequirement(relativeOffset, Set.of(blockId), blockId, true, false, Map.of());
    }

    /**
     * Convenience factory for a hatch requirement.
     *
     * @param relativeOffset offset relative to the controller
     * @param blockId        accepted block id
     * @param ports          default port modes
     * @return a new hatch requirement
     */
    public static PatternRequirement hatch(NodePos relativeOffset, String blockId, Map<DirectionAxis, PortMode> ports) {
        return new PatternRequirement(relativeOffset, Set.of(blockId), blockId, false, true, ports);
    }

    /**
     * @param blockId block id found in the world
     * @return {@code true} if the given block id satisfies this requirement
     */
    public boolean accepts(String blockId) {
        return blockId != null && acceptedBlockIds.contains(blockId.trim());
    }

    /**
     * @param axis facing of the port
     * @return the declared default port mode, never {@code null}
     */
    public PortMode portMode(DirectionAxis axis) {
        if (axis == null) {
            return PortMode.NONE;
        }
        return defaultPorts.getOrDefault(axis, PortMode.NONE);
    }

    /**
     * @return {@code true} if this requirement declares at least one port
     */
    public boolean hasPorts() {
        return !defaultPorts.isEmpty();
    }
}
