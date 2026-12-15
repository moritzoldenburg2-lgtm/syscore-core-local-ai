package de.mts.syscore.platform.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Base block entity renderer following the NeoForge 26.1.2 render-state split.
 *
 * <p>The renderer never touches the world during submission: {@link #createRenderState()} allocates
 * the state instance, {@link #extractRenderState(BlockEntity, BlockEntityRenderState, float, Vec3,
 * ModelFeatureRenderer.CrumblingOverlay)} extracts base and machine state on the main thread, and
 * {@link #submit(BlockEntityRenderState, PoseStack, SubmitNodeCollector, CameraRenderState)} only
 * consumes the extracted state snapshot.</p>
 *
 * @param <T> block entity type
 * @param <S> render state type
 */
public abstract class AbstractSysCoreBer<T extends BlockEntity, S extends BlockEntityRenderState>
        implements BlockEntityRenderer<T, S> {

    /**
     * @return a new render state instance
     */
    @Override
    public abstract S createRenderState();

    /**
     * Populates the base render state via {@link BlockEntityRenderState#extractBase} and delegates
     * machine-specific fields to {@link #extractCustomRenderState(BlockEntity, BlockEntityRenderState, float)}.
     */
    @Override
    public void extractRenderState(
            T blockEntity,
            S renderState,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(blockEntity, renderState, breakProgress);
        extractCustomRenderState(blockEntity, renderState, partialTick);
    }

    /**
     * Optional hook for machine-specific state extraction when camera position and breaking overlay
     * are not needed directly.
     *
     * @param blockEntity source block entity
     * @param renderState state to fill
     * @param partialTick partial tick
     */
    protected void extractCustomRenderState(T blockEntity, S renderState, float partialTick) {
        // no-op by default
    }

    /**
     * Submits the extracted render state to the render graph.
     *
     * @param renderState extracted render state
     * @param poseStack   current pose stack
     * @param collector   submit node collector
     * @param cameraState current camera render state
     */
    @Override
    public abstract void submit(
            S renderState,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraState);
}
