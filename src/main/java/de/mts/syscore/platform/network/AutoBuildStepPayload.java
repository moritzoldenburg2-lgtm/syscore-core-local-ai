package de.mts.syscore.platform.network;

import de.mts.syscore.SysCoreConstants;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Notifies clients that the autocrafter advanced one build step.
 *
 * @param controllerPos position of the multiblock controller, never {@code null}
 * @param patternId     id of the locked build pattern, never {@code null}
 */
public record AutoBuildStepPayload(BlockPos controllerPos, String patternId) implements CustomPacketPayload {

    /** Network type of this payload. */
    public static final CustomPacketPayload.Type<AutoBuildStepPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(SysCoreConstants.MOD_ID, "auto_build_step"));

    /** Stream codec used by the network layer. */
    public static final StreamCodec<ByteBuf, AutoBuildStepPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            AutoBuildStepPayload::controllerPos,
            ByteBufCodecs.STRING_UTF8,
            AutoBuildStepPayload::patternId,
            AutoBuildStepPayload::new);

    public AutoBuildStepPayload {
        Objects.requireNonNull(controllerPos, "controllerPos");
        Objects.requireNonNull(patternId, "patternId");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
