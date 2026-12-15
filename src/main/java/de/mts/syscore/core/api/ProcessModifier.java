package de.mts.syscore.core.api;

/**
 * Immutable multiplier pair applied to a running process.
 *
 * @param speedMultiplier  process speed factor, must be greater than zero
 * @param energyMultiplier energy per operation factor, must be greater than zero
 */
public record ProcessModifier(double speedMultiplier, double energyMultiplier) {

    /** Modifier that leaves speed and energy consumption untouched. */
    public static final ProcessModifier IDENTITY = new ProcessModifier(1.0, 1.0);

    public ProcessModifier {
        if (!(speedMultiplier > 0.0)) {
            throw new IllegalArgumentException("speedMultiplier must be > 0 but was " + speedMultiplier);
        }
        if (!(energyMultiplier > 0.0)) {
            throw new IllegalArgumentException("energyMultiplier must be > 0 but was " + energyMultiplier);
        }
    }
}
