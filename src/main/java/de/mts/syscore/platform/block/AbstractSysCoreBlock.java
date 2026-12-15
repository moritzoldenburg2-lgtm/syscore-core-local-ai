package de.mts.syscore.platform.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Base block for every SysCore machine.
 *
 * <p>The block only carries two boolean flags ({@link #ACTIVE} and {@link #LOCKED}) so that the
 * visual machine state is fully expressed by the block state. That keeps the rendering path
 * zero tick: no block entity renderer is required for the basic on/off/lockout silhouette.</p>
 */
public abstract class AbstractSysCoreBlock extends Block implements EntityBlock {

    /** Machine is currently running / energized. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    /** Machine is locked out by a protection or diagnostic rule. */
    public static final BooleanProperty LOCKED = BooleanProperty.create("locked");

    protected AbstractSysCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false).setValue(LOCKED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE, LOCKED);
    }

    /**
     * @param state block state
     * @return {@code true} if the machine flag is set
     */
    public static boolean isActive(BlockState state) {
        return state.hasProperty(ACTIVE) && state.getValue(ACTIVE);
    }

    /**
     * @param state block state
     * @return {@code true} if the lockout flag is set
     */
    public static boolean isLocked(BlockState state) {
        return state.hasProperty(LOCKED) && state.getValue(LOCKED);
    }

    /**
     * Returns a copy of the given state with both flags applied, skipping unchanged properties so
     * that no redundant state instances are created.
     *
     * @param state  source state
     * @param active new active flag
     * @param locked new locked flag
     * @return updated state, or the source instance when nothing changes
     */
    public static BlockState withFlags(BlockState state, boolean active, boolean locked) {
        BlockState next = state;
        if (next.hasProperty(ACTIVE) && next.getValue(ACTIVE) != active) {
            next = next.setValue(ACTIVE, active);
        }
        if (next.hasProperty(LOCKED) && next.getValue(LOCKED) != locked) {
            next = next.setValue(LOCKED, locked);
        }
        return next;
    }

    @Override
    public abstract BlockEntity newBlockEntity(BlockPos pos, BlockState state);
}
