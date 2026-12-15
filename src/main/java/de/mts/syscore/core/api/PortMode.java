package de.mts.syscore.core.api;

/**
 * Directional role of a single port on a machine or module.
 */
public enum PortMode {

    /** The port is inert and carries nothing. */
    NONE,

    /** The port only accepts a medium. */
    INPUT,

    /** The port only emits a medium. */
    OUTPUT,

    /** The port may both accept and emit a medium. */
    BIDIRECTIONAL
}
