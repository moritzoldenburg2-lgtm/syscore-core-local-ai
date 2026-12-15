package de.mts.syscore.core.api;

/**
 * Reason why a machine or network node is currently locked out.
 *
 * <p>{@link #NONE} means "no lockout active".</p>
 */
public enum LockoutReason {

    /** No lockout. */
    NONE,

    /** Current draw exceeds the rated amperage of the cable or switch. */
    OVERCURRENT,

    /** Connected networks operate at different voltages. */
    VOLTAGE_MISMATCH,

    /** Connected generators are not phase/frequency synchronized. */
    SYNC_MISMATCH,

    /** Frequency drifted outside the configured tolerance band. */
    FREQ_OUT_OF_RANGE,

    /** One or more phases are loaded beyond the imbalance threshold. */
    PHASE_IMBALANCE,

    /** A cable was split across incompatible networks. */
    CABLE_SPLIT_ERROR,

    /** Offered data traffic exceeds the link bandwidth. */
    BANDWIDTH_OVERLOAD,

    /** Aggregate switch traffic exceeds the backplane capacity. */
    SWITCH_OVERLOAD,

    /** Accumulated heat exceeds the thermal limit. */
    THERMAL_OVERLOAD,

    /** Round trip latency exceeded the allowed budget. */
    HIGH_LATENCY,

    /** Explicitly tripped by a player or automation. */
    MANUAL_TRIP
}
