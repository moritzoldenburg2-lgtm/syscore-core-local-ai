package de.mts.syscore.platform.vfx;

import de.mts.syscore.SysCoreConstants;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server to client visual effect trigger.
 *
 * <p>The payload is fire and forget: it carries everything the client needs to spawn a short
 * burst of vanilla particles, so no continuous tick polling is required.</p>
 *
 * @param pos       block position the effect is anchored to, never {@code null}
 * @param eventType kind of effect, never {@code null}
 * @param intensity normalized intensity, clamped to {@code [0.0, 8.0]} on construction
 */
public record VfxPayload(BlockPos pos, VfxEventType eventType, float intensity) implements CustomPacketPayload {

    /** Minimum allowed intensity. */
    public static final float MIN_INTENSITY = 0.0F;

    /** Maximum allowed intensity. */
    public static final float MAX_INTENSITY = 8.0F;

    /** Network type of this payload. */
    public static final CustomPacketPayload.Type<VfxPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(SysCoreConstants.MOD_ID, "vfx_event"));

    /**
     * Stream codec used by the network layer.
     *
     * <p>{@code ByteBufCodecs.idMapper} expects the decoding function ({@code int -> T}) first and
     * the encoding function ({@code T -> int}) second, therefore {@link VfxEventType#byId(int)} is
     * passed before {@link VfxEventType#ordinal()}.</p>
     */
    public static final StreamCodec<ByteBuf, VfxPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            VfxPayload::pos,
            ByteBufCodecs.<VfxEventType>idMapper(VfxEventType::byId, VfxEventType::ordinal),
            VfxPayload::eventType,
            ByteBufCodecs.FLOAT,
            VfxPayload::intensity,
            VfxPayload::new);

    public VfxPayload {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(eventType, "eventType");
        intensity = Math.max(MIN_INTENSITY, Math.min(intensity, MAX_INTENSITY));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Convenience factory for a payload anchored at the center of the given position. */
    public static VfxPayload of(BlockPos pos, VfxEventType eventType, float intensity) {
        return new VfxPayload(pos, eventType, intensity);
    }
}
