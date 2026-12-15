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
 * Diagnostic snapshot of a single grid node, used by the network monitor screens.
 *
 * @param targetPos    position of the inspected node, never {@code null}
 * @param summaryKey   translation key of the human readable summary, never {@code null}
 * @param metricA      first raw metric, e.g. apparent power
 * @param metricB      second raw metric, e.g. phase imbalance
 * @param lockoutName  name of the active lockout reason, never {@code null}
 */
public record NetworkDiagnosticPayload(BlockPos targetPos, String summaryKey, double metricA, double metricB,
                                       String lockoutName) implements CustomPacketPayload {

    /** Network type of this payload. */
    public static final CustomPacketPayload.Type<NetworkDiagnosticPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(SysCoreConstants.MOD_ID, "network_diagnostic"));

    /** Stream codec used by the network layer. */
    public static final StreamCodec<ByteBuf, NetworkDiagnosticPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            NetworkDiagnosticPayload::targetPos,
            ByteBufCodecs.STRING_UTF8,
            NetworkDiagnosticPayload::summaryKey,
            ByteBufCodecs.DOUBLE,
            NetworkDiagnosticPayload::metricA,
            ByteBufCodecs.DOUBLE,
            NetworkDiagnosticPayload::metricB,
            ByteBufCodecs.STRING_UTF8,
            NetworkDiagnosticPayload::lockoutName,
            NetworkDiagnosticPayload::new);

    public NetworkDiagnosticPayload {
        Objects.requireNonNull(targetPos, "targetPos");
        Objects.requireNonNull(summaryKey, "summaryKey");
        Objects.requireNonNull(lockoutName, "lockoutName");
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
