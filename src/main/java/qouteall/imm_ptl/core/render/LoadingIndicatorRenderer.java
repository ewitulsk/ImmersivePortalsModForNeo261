package qouteall.imm_ptl.core.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import qouteall.imm_ptl.core.portal.LoadingIndicatorEntity;

/**
 * Entity renderer for LoadingIndicatorEntity.
 * In MC 26.1, entity renderers use the render state pattern.
 */
public class LoadingIndicatorRenderer extends EntityRenderer<LoadingIndicatorEntity, LoadingIndicatorRenderer.LoadingIndicatorRenderState> {

    public LoadingIndicatorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static class LoadingIndicatorRenderState extends EntityRenderState {
    }

    @Override
    public LoadingIndicatorRenderState createRenderState() {
        return new LoadingIndicatorRenderState();
    }

    @Override
    public void extractRenderState(LoadingIndicatorEntity entity, LoadingIndicatorRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
    }

    @Override
    public void submit(
        LoadingIndicatorRenderState state,
        PoseStack poseStack,
        SubmitNodeCollector submitNodeCollector,
        CameraRenderState camera
    ) {
        // Currently empty - loading indicator text rendering is disabled
    }
}
