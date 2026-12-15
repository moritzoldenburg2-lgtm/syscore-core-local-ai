package de.mts.syscore.core.api;

import java.util.Map;

/**
 * Read-only telemetry surface exposed by every observable node of the network.
 *
 * <p>Implementations must be cheap to query: telemetry is polled every tick and must not allocate
 * beyond the returned metric map.</p>
 */
public interface TelemetryNode {

    /**
     * Returns the globally unique identifier of this node.
     *
     * @return node id, never {@code null}
     */
    String getNodeId();

    /**
     * Returns a snapshot of the current metrics keyed by metric name (for example {@code "voltage"},
     * {@code "amps"}, {@code "throughput"}).
     *
     * @return unmodifiable metric snapshot, never {@code null}
     */
    Map<String, Double> getMetrics();

    /**
     * Returns why this node is locked out, or {@link LockoutReason#NONE} when it is not locked out.
     *
     * @return lockout reason, never {@code null}
     */
    LockoutReason getLockoutReason();

    /**
     * Returns the current lifecycle state.
     *
     * @return machine state, never {@code null}
     */
    MachineState getMachineState();
}
