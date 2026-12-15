package de.mts.syscore.platform.blockentity;

import de.mts.syscore.core.api.LockoutReason;
import de.mts.syscore.core.api.MachineState;
import de.mts.syscore.core.api.NodePos;
import de.mts.syscore.platform.block.AbstractSysCoreBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Base block entity for every SysCore machine.
 *
 * <p>Persistence uses the 26.1.2 {@link ValueOutput}/{@link ValueInput} accessors instead of raw
 * compound tags, and the machine flags are mirrored into the block state only when they actually
 * change so that no unnecessary chunk updates are emitted.</p>
 */
public abstract class AbstractSysCoreBlockEntity extends BlockEntity {

    private static final String KEY_MACHINE_STATE = "machine_state";
    private static final String KEY_LOCKOUT_REASON = "lockout_reason";
    private static final String KEY_ENABLED = "enabled";

    private MachineState machineState = MachineState.IDLE;
    private LockoutReason lockoutReason = LockoutReason.NONE;
    private boolean enabled = true;

    /**
     * @param type  registered block entity type of the concrete implementation
     * @param pos   position of this block entity
     * @param state initial block state
     */
    protected AbstractSysCoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString(KEY_MACHINE_STATE, machineState.name());
        output.putString(KEY_LOCKOUT_REASON, lockoutReason.name());
        output.putBoolean(KEY_ENABLED, enabled);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        machineState = readEnum(input.getStringOr(KEY_MACHINE_STATE, MachineState.IDLE.name()),
                MachineState.values(), MachineState.IDLE);
        lockoutReason = readEnum(input.getStringOr(KEY_LOCKOUT_REASON, LockoutReason.NONE.name()),
                LockoutReason.values(), LockoutReason.NONE);
        enabled = input.getBooleanOr(KEY_ENABLED, true);
    }

    /**
     * Mirrors the runtime flags into the block state. Does nothing when the state already matches,
     * which keeps the zero-tick visual path free of redundant chunk or network updates.
     *
     * @param active new active flag
     * @param locked new locked flag
     */
    public void updateBlockStateFlags(boolean active, boolean locked) {
        if (level == null || level.isClientSide()) {
            return;
        }

        BlockState current = getBlockState();
        if (current == null
                || !current.hasProperty(AbstractSysCoreBlock.ACTIVE)
                || !current.hasProperty(AbstractSysCoreBlock.LOCKED)) {
            return;
        }

        BlockState next = AbstractSysCoreBlock.withFlags(current, active, locked);
        if (next == current) {
            return;
        }

        level.setBlock(worldPosition, next, Block.UPDATE_ALL);
        setChanged();
    }

    /**
     * @return this block entity as grid node position
     */
    public NodePos toNodePos() {
        return new NodePos(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
    }

    public MachineState getMachineState() {
        return machineState;
    }

    public void setMachineState(MachineState state) {
        MachineState previous = this.machineState;
        this.machineState = state == null ? MachineState.IDLE : state;
        setChanged();
        if (previous != this.machineState) {
            onMachineStateChanged(previous, this.machineState);
        }
    }

    public LockoutReason getLockoutReason() {
        return lockoutReason;
    }

    public void setLockoutReason(LockoutReason reason) {
        LockoutReason previous = this.lockoutReason;
        this.lockoutReason = reason == null ? LockoutReason.NONE : reason;
        setChanged();
        if (previous != this.lockoutReason) {
            onLockoutChanged(previous, this.lockoutReason);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        setChanged();
    }

    /** Hook for subclasses, invoked after the machine state actually changed. */
    protected void onMachineStateChanged(MachineState previous, MachineState current) {
        // no-op by default
    }

    /** Hook for subclasses, invoked after the lockout reason actually changed. */
    protected void onLockoutChanged(LockoutReason previous, LockoutReason current) {
        // no-op by default
    }

    private static <E extends Enum<E>> E readEnum(String raw, E[] values, E fallback) {
        if (raw == null || raw.isEmpty()) {
            return fallback;
        }
        for (E value : values) {
            if (value.name().equals(raw)) {
                return value;
            }
        }
        return fallback;
    }
}
