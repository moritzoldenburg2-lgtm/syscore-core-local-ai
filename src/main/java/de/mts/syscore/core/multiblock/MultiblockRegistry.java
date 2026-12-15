package de.mts.syscore.core.multiblock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Registry for {@link MultiblockPattern} definitions.
 * <p>
 * Both the core mod and add-ons register their patterns here so that AR vision, auto build
 * and the structure index can resolve a pattern id at runtime.
 */
public class MultiblockRegistry {

    private static final MultiblockRegistry INSTANCE = new MultiblockRegistry();

    private final Map<String, MultiblockPattern> patterns = new LinkedHashMap<>();

    /**
     * @return the global registry instance
     */
    public static MultiblockRegistry getInstance() {
        return INSTANCE;
    }

    /**
     * Registers a pattern, replacing a previous definition with the same id.
     *
     * @param pattern pattern to register
     */
    public void register(MultiblockPattern pattern) {
        Objects.requireNonNull(pattern, "pattern");
        patterns.put(pattern.patternId(), pattern);
    }

    /**
     * Registers a pattern under an explicit pattern id.
     *
     * @param patternId pattern identifier
     * @param pattern   pattern to register
     */
    public void register(String patternId, MultiblockPattern pattern) {
        Objects.requireNonNull(pattern, "pattern");
        String key = (patternId == null || patternId.isBlank()) ? pattern.patternId() : patternId.trim();
        patterns.put(key, pattern);
    }

    /**
     * Registers a pattern only if the id is still free.
     *
     * @param pattern pattern to register
     * @return {@code true} if the pattern was added
     */
    public boolean registerIfAbsent(MultiblockPattern pattern) {
        Objects.requireNonNull(pattern, "pattern");
        return patterns.putIfAbsent(pattern.patternId(), pattern) == null;
    }

    /**
     * @param patternId pattern identifier
     * @return the pattern, if registered
     */
    public Optional<MultiblockPattern> getPattern(String patternId) {
        if (patternId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(patterns.get(patternId.trim()));
    }

    /**
     * Alias for {@link #getPattern(String)}.
     *
     * @param patternId pattern identifier
     * @return the pattern, if registered
     */
    public Optional<MultiblockPattern> get(String patternId) {
        return getPattern(patternId);
    }

    /**
     * @param patternId pattern identifier
     * @return the registered pattern
     * @throws IllegalArgumentException if the pattern is unknown
     */
    public MultiblockPattern requirePattern(String patternId) {
        return getPattern(patternId).orElseThrow(
                () -> new IllegalArgumentException("Unknown multiblock pattern: " + patternId));
    }

    /**
     * @param patternId pattern identifier
     * @return {@code true} if the pattern is registered
     */
    public boolean contains(String patternId) {
        return patternId != null && patterns.containsKey(patternId.trim());
    }

    /**
     * Removes a pattern definition.
     *
     * @param patternId pattern identifier
     * @return {@code true} if a pattern was removed
     */
    public boolean unregister(String patternId) {
        return patternId != null && patterns.remove(patternId.trim()) != null;
    }

    /**
     * @return all registered patterns in registration order
     */
    public Collection<MultiblockPattern> all() {
        return Collections.unmodifiableCollection(new ArrayList<>(patterns.values()));
    }

    /**
     * @return all registered pattern ids
     */
    public Collection<String> patternIds() {
        return Collections.unmodifiableCollection(new ArrayList<>(patterns.keySet()));
    }

    /**
     * @return number of registered patterns
     */
    public int size() {
        return patterns.size();
    }

    /**
     * Removes all registered patterns.
     */
    public void clear() {
        patterns.clear();
    }
}
