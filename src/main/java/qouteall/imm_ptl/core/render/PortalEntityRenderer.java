package qouteall.imm_ptl.core.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import qouteall.imm_ptl.core.IPCGlobal;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.mc_utils.WireRenderingHelper;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;

/**
 * Entity renderer for Portal entities.
 * In MC 26.1 (from 21.9), entity renderers use the render state pattern
 * with createRenderState(), extractRenderState(), and submit() methods.
 */
@OnlyIn(Dist.CLIENT)
public class PortalEntityRenderer extends EntityRenderer<Portal, PortalEntityRenderer.PortalRenderState> {

    public PortalEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /**
     * Render state class for portal entities.
     * Holds extracted state needed for rendering.
     */
    public static class PortalRenderState extends EntityRenderState {
        public Portal portal;
        public boolean shouldRenderOverlay;
        public boolean shouldRenderDebugMesh;
    }

    @Override
    public PortalRenderState createRenderState() {
        return new PortalRenderState();
    }

    @Override
    public void extractRenderState(Portal portal, PortalRenderState state, float partialTick) {
        super.extractRenderState(portal, state, partialTick);
        state.portal = portal;
        state.shouldRenderOverlay = OverlayRendering.shouldRenderOverlay(portal);
        state.shouldRenderDebugMesh = IPGlobal.debugRenderPortalShapeMesh && !PortalRendering.isRendering();
    }

    @Override
    public void submit(
        PortalRenderState state,
        PoseStack poseStack,
        SubmitNodeCollector submitNodeCollector,
        CameraRenderState camera
    ) {
        Portal portal = state.portal;

        IPCGlobal.renderer.renderPortalInEntityRenderer(portal);

        // Note: overlay and debug mesh rendering would need to be adapted
        // to the new submit-based rendering pipeline in MC 26.1

        super.submit(state, poseStack, submitNodeCollector, camera);
    }
}
