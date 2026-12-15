package de.mts.syscore.platform.registry;

import de.mts.syscore.SysCoreConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Central sound registry of SysCore.
 *
 * <p>All sounds are registered as variable range events so that the audio engine can apply
 * distance clamping and pitch scaling without additional sound variants.</p>
 */
public final class ModSounds {

    /** Deferred sound event register, bound to the stable mod id. */
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, SysCoreConstants.MOD_ID);

    /** Continuous low frequency hum of a running machine. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MACHINE_HUM = register("machine_hum");

    /** Short mechanical relay contact click used on state transitions. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RELAY_CLICK = register("relay_click");

    /** Heavy breaker trip used on lockout or trip events. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BREAKER_TRIP = register("breaker_trip");

    /** Placement confirmation of an autocrafter / auto build step. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AR_BUILD_PLACE = register("ar_build_place");

    /** Scan ping used by the autocrafter scanning routine. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AR_SCAN_PING = register("ar_scan_ping");

    private ModSounds() {
        throw new AssertionError("utility class");
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(SysCoreConstants.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }
}
