package de.mts.syscore.core.crafting;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Core logic of an autocrafter.
 * <p>
 * The autocrafter owns a locked 3x3 pattern (required inputs plus a single output) and runs
 * deterministic crafting cycles from an input buffer into an output buffer. A cycle only runs
 * when every input is available and the output buffer still has room for one batch.
 */
public class AutocrafterLogic {

    private final Map<String, Integer> requiredInputs;
    private final String outputItemId;
    private final int outputCount;

    /**
     * @param requiredInputs locked input pattern, every amount must be positive
     * @param outputItemId   produced item id
     * @param outputCount    amount produced per cycle
     */
    public AutocrafterLogic(Map<String, Integer> requiredInputs, String outputItemId, int outputCount) {
        if (requiredInputs == null || requiredInputs.isEmpty()) {
            throw new IllegalArgumentException("Autocrafter pattern requires at least one input");
        }
        if (outputItemId == null || outputItemId.isBlank()) {
            throw new IllegalArgumentException("Autocrafter pattern requires an output item id");
        }
        if (outputCount <= 0) {
            throw new IllegalArgumentException("outputCount must be positive but was " + outputCount);
        }

        Map<String, Integer> normalized = new TreeMap<>();
        for (Map.Entry<String, Integer> entry : requiredInputs.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                continue;
            }
            int amount = entry.getValue() == null ? 0 : entry.getValue();
            if (amount <= 0) {
                throw new IllegalArgumentException(
                        "Input '" + entry.getKey() + "' requires a positive amount but was " + amount);
            }
            normalized.put(entry.getKey().trim(), amount);
        }
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Autocrafter pattern requires at least one valid input");
        }

        this.requiredInputs = Collections.unmodifiableMap(normalized);
        this.outputItemId = outputItemId.trim();
        this.outputCount = outputCount;
    }

    /**
     * @return the locked input pattern
     */
    public Map<String, Integer> requiredInputs() {
        return requiredInputs;
    }

    public Map<String, Integer> getRequiredInputs() {
        return requiredInputs;
    }

    /**
     * @return the produced item id
     */
    public String outputItemId() {
        return outputItemId;
    }

    public String getOutputItemId() {
        return outputItemId;
    }

    /**
     * @return amount produced per cycle
     */
    public int outputCount() {
        return outputCount;
    }

    public int getOutputCount() {
        return outputCount;
    }

    /**
     * @param inputBuffer current input buffer
     * @return {@code true} if every required input is available
     */
    public boolean hasInputs(Map<String, Integer> inputBuffer) {
        if (inputBuffer == null) {
            return false;
        }
        for (Map.Entry<String, Integer> entry : requiredInputs.entrySet()) {
            if (nullToZero(inputBuffer.get(entry.getKey())) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    /**
     * @param outputBuffer   current output buffer
     * @param maxOutputStack maximum stack size of the output buffer
     * @return {@code true} if one more batch fits into the output buffer
     */
    public boolean hasOutputSpace(Map<String, Integer> outputBuffer, int maxOutputStack) {
        if (outputBuffer == null || maxOutputStack <= 0) {
            return false;
        }
        return nullToZero(outputBuffer.get(outputItemId)) + outputCount <= maxOutputStack;
    }

    /**
     * Runs a single crafting cycle if possible.
     * <p>
     * Both buffers are mutated in place when the cycle succeeds.
     *
     * @param inputBuffer    input buffer, mutated on success
     * @param outputBuffer   output buffer, mutated on success
     * @param maxOutputStack maximum stack size of the output buffer
     * @return {@code true} if a cycle was executed
     */
    public boolean tryCraft(Map<String, Integer> inputBuffer, Map<String, Integer> outputBuffer, int maxOutputStack) {
        if (!hasInputs(inputBuffer) || !hasOutputSpace(outputBuffer, maxOutputStack)) {
            return false;
        }
        for (Map.Entry<String, Integer> entry : requiredInputs.entrySet()) {
            int remaining = nullToZero(inputBuffer.get(entry.getKey())) - entry.getValue();
            if (remaining > 0) {
                inputBuffer.put(entry.getKey(), remaining);
            } else {
                inputBuffer.remove(entry.getKey());
            }
        }
        outputBuffer.merge(outputItemId, outputCount, Integer::sum);
        return true;
    }

    /**
     * @param inputBuffer    current input buffer
     * @param outputBuffer   current output buffer
     * @param maxOutputStack maximum stack size of the output buffer
     * @return how many cycles could run right now
     */
    public int maxCycles(Map<String, Integer> inputBuffer, Map<String, Integer> outputBuffer, int maxOutputStack) {
        if (inputBuffer == null || outputBuffer == null || maxOutputStack <= 0) {
            return 0;
        }
        int cycles = Integer.MAX_VALUE;
        for (Map.Entry<String, Integer> entry : requiredInputs.entrySet()) {
            int available = nullToZero(inputBuffer.get(entry.getKey()));
            cycles = Math.min(cycles, available / entry.getValue());
        }
        int space = (maxOutputStack - nullToZero(outputBuffer.get(outputItemId))) / outputCount;
        cycles = Math.min(cycles, Math.max(0, space));
        return cycles == Integer.MAX_VALUE ? 0 : cycles;
    }

    /**
     * @param otherInputs    other input pattern
     * @param otherOutput    other output item id
     * @param otherCount     other output count
     * @return {@code true} if both patterns are identical
     */
    public boolean matches(Map<String, Integer> otherInputs, String otherOutput, int otherCount) {
        return outputCount == otherCount
                && outputItemId.equals(otherOutput)
                && requiredInputs.equals(otherInputs);
    }

    @Override
    public String toString() {
        return "AutocrafterLogic[" + requiredInputs + " -> " + outputCount + "x " + outputItemId + "]";
    }

    private static int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * @param requiredInputs input pattern
     * @param outputItemId   output item id
     * @param outputCount    output count
     * @return a new locked autocrafter pattern
     */
    public static AutocrafterLogic of(Map<String, Integer> requiredInputs, String outputItemId, int outputCount) {
        Objects.requireNonNull(requiredInputs, "requiredInputs");
        return new AutocrafterLogic(requiredInputs, outputItemId, outputCount);
    }
}
