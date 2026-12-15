package de.mts.syscore.platform.audio;

import de.mts.syscore.core.api.MachineState;
import de.mts.syscore.platform.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * Central audio hook for machine state transitions.
 *
 * <p>The hook is intentionally stateless: gameplay code reports a transition, the hook decides
 * which cue plays and scales the playback pitch with the current grid frequency so that a
 * 47 Hz grid sounds visibly "slower" than a 53 Hz grid.</p>
 */
public final class MachineAudioHook {

    /** Nominal grid frequency used as pitch reference. */
    public static final double NOMINAL_FREQUENCY_HZ = 50.0D;

    /** Lower pitch bound. */
    public static final float MIN_PITCH = 0.5F;

    /** Upper pitch bound. */
    public static final float MAX_PITCH = 1.8F;

    /** Default playback volume. */
    public static final float DEFAULT_VOLUME = 1.0F;

    private MachineAudioHook() {
        throw new AssertionError("utility class");
    }

    /**
     * Plays the cue that matches the given transition.
     *
     * @param level      level to play in, ignored when {@code null}
     * @param pos        position of the machine
     * @param previous   state before the transition
     * @param current    state after the transition
     * @param frequencyHz current grid frequency in hertz
     */
    public static void onStateTransition(Level level, BlockPos pos, MachineState previous, MachineState current,
                                         double frequencyHz) {
        if (level == null || pos == null || previous == null || current == null || previous == current) {
            return;
        }

        float pitch = computeFrequencyPitch(frequencyHz);

        if (isLockout(current)) {
            play(level, pos, ModSounds.BREAKER_TRIP.value(), pitch);
            return;
        }

        if (current == MachineState.RUNNING || current == MachineState.IDLE) {
            play(level, pos, ModSounds.RELAY_CLICK.value(), pitch);
        }
    }

    /**
     * Maps a grid frequency onto a bounded playback pitch.
     *
     * @param frequencyHz current grid frequency in hertz
     * @return pitch clamped to {@code [0.5, 1.8]}
     */
    public static float computeFrequencyPitch(double frequencyHz) {
        if (Double.isNaN(frequencyHz)) {
            return MIN_PITCH;
        }
        return Math.clamp((float) (frequencyHz / NOMINAL_FREQUENCY_HZ), MIN_PITCH, MAX_PITCH);
    }

    /**
     * Plays an arbitrary machine sound at the given position.
     *
     * @param level target level
     * @param pos   position
     * @param sound sound event, ignored when {@code null}
     * @param pitch playback pitch
     */
    public static void play(Level level, BlockPos pos, SoundEvent sound, float pitch) {
        if (level == null || pos == null || sound == null) {
            return;
        }
        level.playSound(null, pos, sound, SoundSource.BLOCKS, DEFAULT_VOLUME, pitch);
    }

    private static boolean isLockout(MachineState state) {
        return state == MachineState.LOCKOUT || state == MachineState.TRIPPED;
    }
}
