package de.mts.syscore.core.api;

/**
 * Lifecycle state of a machine or modular bay.
 */
public enum MachineState {

    /** Powered but not processing. */
    IDLE,

    /** Actively processing. */
    RUNNING,

    /** Temporarily blocked by a {@link LockoutReason}, may recover automatically. */
    LOCKOUT,

    /** Manually tripped, requires an explicit reset. */
    TRIPPED
}
