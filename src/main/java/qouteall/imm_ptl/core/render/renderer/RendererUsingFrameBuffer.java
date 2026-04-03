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
        renderPortals(modelView);
    }
    
    @Override
    public void finishRendering() {
    
    }
    
    @Override
    public void prepareRendering() {
        secondaryFrameBuffer.prepare();
        
        GlStateManager._enableDepthTest();
        
        GL11.glDisable(GL11.GL_STENCIL_TEST);
    
        IPPortingLibCompat.setIsStencilEnabled(client().getMainRenderTarget(), false);
//        ((IEFrameBuffer) client().getMainRenderTarget()).setIsStencilBufferEnabledAndReload(false);
    }
    
    private static int diagCounter = 0;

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

        // Verify the redirect worked
        boolean redirectOk = (client().getMainRenderTarget() == secondaryFrameBuffer.fb);
        boolean sameTarget = (oldFrameBuffer == secondaryFrameBuffer.fb);

        // MC 26.1: The GL clear below is a no-op for the frame graph (frame graph
        // manages its own clears via CommandEncoder). Remove the stale GL calls.

        renderPortalContent(portal);

        ((IEMinecraftClient) client()).ip_setFrameBuffer(oldFrameBuffer);

        PortalRendering.popPortalLayer();

        diagCounter++;
        if (diagCounter % 60 == 1) {
            org.slf4j.LoggerFactory.getLogger("ImmPtl").info(
                "[DIAG] redirectOk={} sameTarget={} oldFb={}x{} secFb={}x{} secColor={} secDepth={}",
                redirectOk, sameTarget,
                oldFrameBuffer.width, oldFrameBuffer.height,
                secondaryFrameBuffer.fb.width, secondaryFrameBuffer.fb.height,
                secondaryFrameBuffer.fb.getColorTextureView() != null,
                secondaryFrameBuffer.fb.getDepthTextureView() != null
            );
        }

        CHelper.enableDepthClamp();
        renderSecondBufferIntoMainBuffer(portal, modelView);
        CHelper.disableDepthClamp();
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
