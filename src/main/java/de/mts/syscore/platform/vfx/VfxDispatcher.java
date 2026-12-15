package de.mts.syscore.platform.vfx;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Event driven visual effect dispatcher.
 *
 * <p>Server side code calls {@link #dispatch(ServerLevel, BlockPos, VfxEventType, float)} exactly
 * once per logical event (state transition, scan tick, build step). The client only reacts to the
 * received payload and spawns a short burst of vanilla particles, so no per tick polling and no
 * persistent effect bookkeeping is needed.</p>
 */
public final class VfxDispatcher {

    private VfxDispatcher() {
        throw new AssertionError("utility class");
    }

    /**
     * Sends a visual event to all players tracking the chunk containing {@code pos}.
     *
     * @param level     server side level, ignored when {@code null}
     * @param pos       anchor position of the effect
     * @param type      kind of effect
     * @param intensity normalized intensity, clamped by the payload
     */
    public static void dispatch(ServerLevel level, BlockPos pos, VfxEventType type, float intensity) {
        if (level == null || pos == null || type == null) {
            return;
        }
        VfxPayload payload = new VfxPayload(pos.immutable(), type, intensity);
        PacketDistributor.sendToPlayersTrackingChunk(level, ChunkPos.containing(pos), payload);
    }

    /**
     * Client side entry point. Must only be invoked from the client bound payload handler.
     *
     * @param payload received payload
     * @param context payload context, used to hop onto the render thread
     */
    public static void handleClient(VfxPayload payload, IPayloadContext context) {
        if (payload == null || context == null) {
            return;
        }
        context.enqueueWork(() -> ClientVfx.spawn(payload));
    }

    /**
     * Lazily loaded client only helper. Keeping the Minecraft client access inside a nested class
     * guarantees that this dispatcher stays loadable on a dedicated server.
     */
    private static final class ClientVfx {

        private ClientVfx() {
            throw new AssertionError("utility class");
        }

        private static void spawn(VfxPayload payload) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }

            double x = payload.pos().getX() + 0.5D;
            double y = payload.pos().getY() + 0.5D;
            double z = payload.pos().getZ() + 0.5D;
            float intensity = payload.intensity();

            switch (payload.eventType()) {
                case ELECTRICAL_ARC -> {
                    int count = Math.max(1, Math.round(6.0F * intensity));
                    for (int i = 0; i < count; i++) {
                        addParticle(level, ParticleTypes.ELECTRIC_SPARK,
                                x + jitter(0.35D),
                                y + jitter(0.35D),
                                z + jitter(0.35D),
                                0.0D, 0.0D, 0.0D);
                    }
                }
                case OVERLOAD_SMOKE -> {
                    int count = Math.max(1, Math.round(4.0F * intensity));
                    for (int i = 0; i < count; i++) {
                        addParticle(level, ParticleTypes.LARGE_SMOKE,
                                x + jitter(0.22D),
                                y + 0.25D + jitter(0.18D),
                                z + jitter(0.22D),
                                0.0D, 0.01D, 0.0D);
                    }
                }
                case AR_SCAN_HIGHLIGHT -> {
                    int count = Math.max(6, Math.round(12.0F * intensity));
                    double radius = 0.55D;
                    for (int i = 0; i < count; i++) {
                        double angle = (2.0D * Math.PI * (double) i) / (double) count;
                        addParticle(level, ParticleTypes.END_ROD,
                                x + Math.cos(angle) * radius,
                                y,
                                z + Math.sin(angle) * radius,
                                0.0D, 0.0D, 0.0D);
                    }
                }
                default -> {
                    // no visual mapping for unknown event types
                }
            }
        }

        /**
         * Client side particle emission. {@link ClientLevel} only exposes the per particle
         * {@code addParticle} variant, the batched {@code sendParticles} overload lives on the
         * server side {@code Level}.
         *
         * @param level client level
         * @param type  particle options
         * @param x     x position
         * @param y     y position
         * @param z     z position
         * @param vx    x speed
         * @param vy    y speed
         * @param vz    z speed
         */
        private static void addParticle(ClientLevel level, ParticleOptions type,
                                        double x, double y, double z,
                                        double vx, double vy, double vz) {
            level.addParticle(type, x, y, z, vx, vy, vz);
        }

        /**
         * @param spread total spread in blocks
         * @return symmetric random offset in {@code [-spread / 2, spread / 2]}
         */
        private static double jitter(double spread) {
            return (ThreadLocalRandom.current().nextDouble() - 0.5D) * spread;
        }
    }
}
