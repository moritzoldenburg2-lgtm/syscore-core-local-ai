package de.mts.syscore.core.multiblock;

import de.mts.syscore.core.api.NodePos;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Outcome of a structure validation run.
 * <p>
 * The three position sets map one to one onto the AR vision rendering states:
 * <ul>
 *     <li>{@link #matchedPositions()} - green, requirement satisfied</li>
 *     <li>{@link #missingPositions()} - blue, no block present, value is the expected block id</li>
 *     <li>{@link #wrongBlockPositions()} - red, wrong block present, value is the block id found in the world</li>
 * </ul>
 *
 * @param valid               {@code true} if neither missing nor wrong positions exist
 * @param matchedPositions    positions that already satisfy their requirement
 * @param missingPositions    empty positions mapped to the expected block id
 * @param wrongBlockPositions occupied positions mapped to the block id actually found
 */
public record MultiblockValidationResult(boolean valid,
                                         Set<NodePos> matchedPositions,
                                         Map<NodePos, String> missingPositions,
                                         Map<NodePos, String> wrongBlockPositions) {

    public MultiblockValidationResult {
        Set<NodePos> matched = matchedPositions == null ? Set.of() : new LinkedHashSet<>(matchedPositions);
        matchedPositions = Collections.unmodifiableSet(matched);
        missingPositions = missingPositions == null
                ? Map.of()
                : Collections.unmodifiableMap(new java.util.LinkedHashMap<>(missingPositions));
        wrongBlockPositions = wrongBlockPositions == null
                ? Map.of()
                : Collections.unmodifiableMap(new java.util.LinkedHashMap<>(wrongBlockPositions));
    }

    /**
     * @param matchedPositions positions that already satisfy their requirement
     * @return a fully valid result
     */
    public static MultiblockValidationResult complete(Set<NodePos> matchedPositions) {
        return new MultiblockValidationResult(true, matchedPositions, Map.of(), Map.of());
    }

    /**
     * @return total number of positions covered by this validation
     */
    public int totalPositions() {
        return matchedPositions.size() + missingPositions.size() + wrongBlockPositions.size();
    }

    /**
     * @return all positions that still need attention, matched positions excluded
     */
    public Set<NodePos> unresolvedPositions() {
        Set<NodePos> unresolved = new LinkedHashSet<>(missingPositions.keySet());
        unresolved.addAll(wrongBlockPositions.keySet());
        return Collections.unmodifiableSet(unresolved);
    }

    /**
     * @return {@code true} if nothing has to be built or replaced anymore
     */
    public boolean isComplete() {
        return valid;
    }
}
