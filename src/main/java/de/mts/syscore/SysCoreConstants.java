package de.mts.syscore;

/**
 * Central, framework-free constants for SysCore Core.
 *
 * <p>This class intentionally has no dependency on Minecraft or NeoForge classes so that it can be
 * reused from tooling, data packs, servers or unit tests without bootstrapping a game environment.</p>
 */
public final class SysCoreConstants {

    /** Stable mod identifier used for registrations, config files and network channels. */
    public static final String MOD_ID = "syscore";

    /** Nominal three-phase line voltage in volt. */
    public static final double NOMINAL_VOLTAGE_V = 400.0;

    /** Nominal grid frequency in hertz. */
    public static final double NOMINAL_FREQUENCY_HZ = 50.0;

    /** Maximum tolerated deviation from the nominal frequency before a node is considered out of sync. */
    public static final double SYNC_TOLERANCE_HZ = 0.5;

    /** Maximum continuous current a single core cable may carry in amps. */
    public static final double CORE_CABLE_MAX_AMPS = 63.0;

    /** Nominal bandwidth of a core data cable in megabits per second. */
    public static final double CORE_DATA_BANDWIDTH_MBPS = 1000.0;

    /** Nominal backplane bandwidth of a core network switch in megabits per second. */
    public static final double CORE_SWITCH_BACKPLANE_MBPS = 4000.0;

    /** Nominal fluid throughput of a core fluid conduit in millibuckets per tick. */
    public static final int CORE_FLUID_FLOW_MB_PER_TICK = 1000;

    private SysCoreConstants() {
        throw new AssertionError("SysCoreConstants is not instantiable");
    }
}
