package de.mts.syscore.platform.vfx;

/**
 * Visual event kinds that can be dispatched to tracking clients.
 *
 * <p>The ordinal is part of the network contract, therefore new constants must only be
 * appended and never reordered.</p>
 */
public enum VfxEventType {

    /** Crisp electrical arcing at a busbar, breaker or coil. */
    ELECTRICAL_ARC,

    /** Overload smoke rising from a stressed machine housing. */
    OVERLOAD_SMOKE,

    /** Highlight ring used by the autocrafter scan routine. */
    AR_SCAN_HIGHLIGHT;

    /**
     * Resolves a wire id back into the matching event type.
     *
     * <p>This is the inverse mapping of {@link #ordinal()} and is used by the stream codec so
     * that an out of range id fails with a meaningful {@link IllegalArgumentException} instead of
     * an {@link ArrayIndexOutOfBoundsException}.</p>
     *
     * @param id ordinal written by the server
     * @return the matching event type, never {@code null}
     * @throws IllegalArgumentException if the id is outside of the known range
     */
    public static VfxEventType byId(int id) {
        VfxEventType[] values = values();
        if (id < 0 || id >= values.length) {
            throw new IllegalArgumentException("Unknown VfxEventType id: " + id);
        }
        return values[id];
    }
}
