package de.mts.syscore.core.api;

import java.util.Map;
import java.util.Optional;

/**
 * A physical carrier (DIN rail, rack, chassis) that hosts swappable modules in numbered slots.
 */
public interface ModularBay {

    /**
     * Returns the carrier type, for example {@code "DIN_RAIL"} or {@code "RACK_U"}.
     *
     * @return bay type, never {@code null}
     */
    String getBayType();

    /**
     * Returns the number of addressable slots.
     *
     * @return slot count, always greater than zero
     */
    int getSlotCapacity();

    /**
     * Returns the module installed in the given slot.
     *
     * @param slot zero based slot index
     * @return the module id, or empty if the slot is vacant
     */
    Optional<String> getModuleId(int slot);

    /**
     * Installs a module into a vacant slot.
     *
     * @param slot     zero based slot index
     * @param moduleId module to install, must not be {@code null}
     * @return {@code true} if the module was installed
     */
    boolean installModule(int slot, String moduleId);

    /**
     * Removes the module from the given slot.
     *
     * @param slot zero based slot index
     * @return {@code true} if a module was removed
     */
    boolean removeModule(int slot);

    /**
     * Returns all occupied slots.
     *
     * @return unmodifiable map of slot index to module id, never {@code null}
     */
    Map<Integer, String> getInstalledModules();
}
