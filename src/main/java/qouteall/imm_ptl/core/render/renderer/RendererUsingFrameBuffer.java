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
    private static int debugPortalRenderCount = 0;
    
    @Override
    public void onBeforeTranslucentRendering(Matrix4f modelView) {
        // MC 26.1: the old pre-translucent hook no longer fires reliably.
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

        debugPortalRenderCount++;
        if (debugPortalRenderCount % 60 == 1) {
            org.slf4j.LoggerFactory.getLogger("ImmPtlFrameBuffer").info(
                "[ImmPtl FrameBufferDebug] onBeforeHandRendering frame={} dim={}",
                debugPortalRenderCount,
                client().level != null ? client().level.dimension().identifier() : "null"
            );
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

        org.slf4j.LoggerFactory.getLogger("ImmPtlFrameBuffer").info(
            "[ImmPtl FrameBufferDebug] doRenderPortal {} dest={}",
            portal, portal.getDestDim().identifier()
        );
        
        PortalRendering.pushPortalLayer(portal);
        
        RenderTarget oldFrameBuffer = client().getMainRenderTarget();
        
        ((IEMinecraftClient) client()).ip_setFrameBuffer(secondaryFrameBuffer.fb);

        GL11.glClearColor(1, 0, 1, 1);
        GL11.glClearDepth(1);
        GlStateManager._clear(
            GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
        );
        GL11.glDisable(GL11.GL_STENCIL_TEST);
        
        renderPortalContent(portal);
        
        ((IEMinecraftClient) client()).ip_setFrameBuffer(oldFrameBuffer);
        
        PortalRendering.popPortalLayer();
        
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
