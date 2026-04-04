package qouteall.imm_ptl.core.render.renderer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.compat.IPPortingLibCompat;
import qouteall.imm_ptl.core.ducks.IEMinecraftClient;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.render.FrontClipping;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.QueryManager;
import qouteall.imm_ptl.core.render.SecondaryFrameBuffer;
import qouteall.imm_ptl.core.render.ViewAreaRenderer;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;

import java.util.List;

public class RendererUsingFrameBuffer extends PortalRenderer {
    SecondaryFrameBuffer secondaryFrameBuffer = new SecondaryFrameBuffer();
    @Override
    public void onBeforeTranslucentRendering(Matrix4f modelView) {
    }

    @Override
    public void onAfterTranslucentRendering(Matrix4f modelView) {
    }

    @Override
    public void onHandRenderingEnded() {
    }

    @Override
    public void onBeforeHandRendering(Matrix4f modelView) {
        if (PortalRendering.isRendering()) {
            return;
        }

        // Skip portal rendering for a few frames after dimension change.
        // portalTransitionFrameSkip is set in changePlayerDimension() and
        // persists across tick/render boundaries (unlike isTeleportingFrame).
        if (qouteall.imm_ptl.core.teleportation.ClientTeleportationManager.portalTransitionFrameSkip > 0) {
            return;
        }

        // Save the model-view matrix. Portal rendering (testShouldRenderPortal →
        // ViewAreaRenderer.renderPortalArea) overwrites it with the view rotation via
        // RenderSystem.getModelViewMatrix().set(). Vanilla's renderItemInHand() expects
        // the model-view to be in its pre-portal-rendering state (identity at stack
        // depth 0). Without this save/restore, the view rotation gets applied twice
        // and the hand flips/freezes.
        Matrix4f savedModelView = new Matrix4f(RenderSystem.getModelViewMatrix());

        renderPortals(modelView);

        // Restore the model-view matrix so vanilla hand rendering works correctly
        RenderSystem.getModelViewStack().clear();
        RenderSystem.getModelViewMatrix().set(savedModelView);
    }
    
    @Override
    public void finishRendering() {
    
    }
    
    @Override
    public void prepareRendering() {
        secondaryFrameBuffer.prepare();

        GlStateManager._enableDepthTest();
        GL11.glDisable(GL11.GL_STENCIL_TEST);
    }
    
    protected void doRenderPortal(
        Portal portal,
        Matrix4f modelView
    ) {
        if (PortalRendering.isRendering()) {
            //only support one-layer portal
            return;
        }

        if (!testShouldRenderPortal(portal, modelView)) {
            return;
        }

        PortalRendering.pushPortalLayer(portal);

        RenderTarget oldFrameBuffer = client().getMainRenderTarget();

        ((IEMinecraftClient) client()).ip_setFrameBuffer(secondaryFrameBuffer.fb);

        renderPortalContent(portal);

        // Flush shared buffer sources BEFORE restoring the main framebuffer.
        // The secondary FeatureRenderDispatcher uses the main renderBuffers'
        // bufferSource (shared). Portal entity equipment (swords, armor, tools)
        // batches draws in this shared source. Without flushing here, those
        // draws persist and get flushed during the outer world's endBatch(),
        // causing nether mob equipment to appear floating in the overworld.
        client().renderBuffers().bufferSource().endBatch();

        ((IEMinecraftClient) client()).ip_setFrameBuffer(oldFrameBuffer);

        PortalRendering.popPortalLayer();

        renderSecondBufferIntoMainBuffer(portal, modelView);
    }
    
    @Override
    public void renderPortalInEntityRenderer(Portal portal) {
        //nothing
    }
    
    @Override
    public boolean replaceFrameBufferClearing() {
        return false;
    }
    
    private boolean testShouldRenderPortal(
        Portal portal,
        Matrix4f modelView
    ) {
        FrontClipping.updateInnerClipping(modelView);
        return QueryManager.renderAndGetDoesAnySamplePass(() -> {
            // The visibility query should only test coverage against the current depth buffer.
            // Writing color/depth here mutates the outer frame and can turn a nearby portal
            // into what looks like a fullscreen overlay after teleport.
            ViewAreaRenderer.renderPortalArea(
                portal, Vec3.ZERO,
                modelView,
                new Matrix4f(),
                true, false,
                false, true
            );
        });
    }
    
    private void renderSecondBufferIntoMainBuffer(Portal portal, Matrix4f modelView) {
        MyRenderHelper.drawPortalAreaWithFramebuffer(
            portal,
            secondaryFrameBuffer.fb,
            modelView,
            new Matrix4f()
        );
    }
    
    protected void renderPortals(Matrix4f modelView) {
        List<Portal> portalsToRender = getPortalsToRender(modelView);
    
        for (Portal portal : portalsToRender) {
            doRenderPortal(portal, modelView);
        }
    }
}
