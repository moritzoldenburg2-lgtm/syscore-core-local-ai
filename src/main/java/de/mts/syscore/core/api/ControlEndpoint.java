package de.mts.syscore.core.api;

/**
 * Minimal write surface used to enable/disable a node and to clear lockouts.
 */
public interface ControlEndpoint {

    /**
     * @return {@code true} if the node is currently enabled
     */
    boolean isEnabled();

    /**
     * Enables or disables the node. Disabling must release all held resources.
     *
     * @param enabled desired state
     */
    void setEnabled(boolean enabled);

    /**
     * Attempts to clear the current lockout.
     *
     * @return {@code true} if the lockout was cleared and the node resumed operation
     */
    boolean resetLockout();
}
