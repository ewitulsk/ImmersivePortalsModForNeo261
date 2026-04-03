package qouteall.imm_ptl.core.render.renderer;

import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.compat.IPPortingLibCompat;
import qouteall.imm_ptl.core.ducks.IEMinecraftClient;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalRenderInfo;
import qouteall.imm_ptl.core.render.FrontClipping;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.SecondaryFrameBuffer;
import qouteall.imm_ptl.core.render.ViewAreaRenderer;
import qouteall.imm_ptl.core.render.context_management.FogRendererContext;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;

import java.util.List;

import static org.lwjgl.opengl.GL11.*;

public class RendererUsingStencil extends PortalRenderer {

    public static boolean skipFrameGraphClear = false;

    // MC 26.1: Secondary framebuffer for portal content rendering.
    private final SecondaryFrameBuffer secondaryFrameBuffer = new SecondaryFrameBuffer();

    @Override
    public boolean replaceFrameBufferClearing() {
        // MC 26.1: Frame graph handles clearing on the secondary buffer now.
        // No need to intercept clearing.
        return false;
    }

    @Override
    public void onBeforeTranslucentRendering(Matrix4f modelView) {
        // MC 26.1: This hook is no longer called (the old injection point
        // inside the frame graph doesn't exist). Portal rendering is now
        // triggered from onBeforeHandRendering instead.
    }

    // MC 26.1: Wire up portal rendering via onBeforeHandRendering,
    // which fires after the frame graph has completed (outer world fully rendered)
    // but before hand items are drawn.
    private static int debugHandRenderCount = 0;

    @Override
    public void onBeforeHandRendering(Matrix4f modelView) {
        debugHandRenderCount++;
        if (debugHandRenderCount % 60 == 1) {
            org.slf4j.LoggerFactory.getLogger("ImmPtlStencil").info(
                "[ImmPtl StencilDebug] onBeforeHandRendering called frame={}",
                debugHandRenderCount
            );
        }
        doPortalRendering(modelView);
    }

    private static int debugPortalRenderCount = 0;

    protected void doPortalRendering(Matrix4f modelView) {
        // MC 26.1 DEBUG: Skip recursive portal rendering to isolate the issue.
        // When rendering a portal world, its GameRenderer.renderLevel() fires
        // onBeforeHandRendering again. Prevent recursive portal rendering for now.
        if (PortalRendering.isRendering()) {
            return;
        }

        GlStateManager._enableDepthTest();
        GlStateManager._depthMask(true);

        net.minecraft.util.profiling.Profiler.get().popPush("render_portal_total");
        renderPortals(modelView);
        if (PortalRendering.isRendering()) {
            setStencilStateForWorldRendering();
        }
        else {
            myFinishRendering();
        }
    }

    protected void renderPortals(Matrix4f modelView) {
        List<Portal> portalsToRender = getPortalsToRender(modelView);

        debugPortalRenderCount++;
        if (debugPortalRenderCount % 60 == 1) {
            // Count portal entities in the world
            int portalEntityCount = 0;
            for (net.minecraft.world.entity.Entity e : client().level.entitiesForRendering()) {
                if (e instanceof Portal) portalEntityCount++;
            }
            org.slf4j.LoggerFactory.getLogger("ImmPtlStencil").info(
                "[ImmPtl StencilDebug] renderPortals called, portalsToRender={} portalEntitiesInWorld={} isRendering={} dim={}",
                portalsToRender.size(), portalEntityCount, PortalRendering.isRendering(),
                client().level.dimension().identifier()
            );
        }

        for (Portal portal : portalsToRender) {
            org.slf4j.LoggerFactory.getLogger("ImmPtlStencil").info(
                "[ImmPtl StencilDebug] doRenderPortal: {} dest={}",
                portal, portal.getDestDim().identifier()
            );
            doRenderPortal(portal, modelView);
        }
    }

    @Override
    public void onAfterTranslucentRendering(Matrix4f modelView) {

    }

    @Override
    public void onHandRenderingEnded() {
        //nothing
    }

    @Override
    public void prepareRendering() {
        if (!IPPortingLibCompat.getIsStencilEnabled(client().getMainRenderTarget())) {
            IPPortingLibCompat.setIsStencilEnabled(client().getMainRenderTarget(), true);
        }

        secondaryFrameBuffer.prepare();

        GL11.glClearStencil(0);
        GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);

        GlStateManager._enableDepthTest();
        GL11.glEnable(GL_STENCIL_TEST);

    }

    @Override
    public void finishRendering() {
        //nothing
    }

    private void myFinishRendering() {
        GL11.glStencilFunc(GL_ALWAYS, 2333, 0xFF);
        GL11.glStencilOp(GL_KEEP, GL_KEEP, GL_KEEP);

        GL11.glDisable(GL_STENCIL_TEST);
        GlStateManager._enableDepthTest();
    }

    protected void doRenderPortal(
        Portal portal,
        Matrix4f modelView
    ) {
        if (shouldSkipRenderingInsideFuseViewPortal(portal)) {
            return;
        }

        int outerPortalStencilValue = PortalRendering.getPortalLayer();

        // MC 26.1 approach:
        // 1. Mark stencil for portal area (portal area = outerPortalStencilValue + 1)
        // 2. Clear depth ONLY in portal area (so portal world terrain can render there)
        // 3. Skip frame graph clear & render portal world on top of outer world
        //    - Inside portal: depth=1.0, portal terrain/sky renders
        //    - Outside portal: outer world depth blocks portal terrain

        net.minecraft.util.profiling.Profiler.get().push("render_view_area");
        renderPortalViewAreaToStencil(portal, modelView);
        net.minecraft.util.profiling.Profiler.get().pop();

        PortalRendering.pushPortalLayer(portal);
        int thisPortalStencilValue = outerPortalStencilValue + 1;

        // Clear depth in portal area so portal world can render there
        if (!portal.isFuseView()) {
            net.minecraft.util.profiling.Profiler.get().push("clear_depth_of_view_area");
            clearDepthOfThePortalViewArea(portal);
            net.minecraft.util.profiling.Profiler.get().pop();
        }

        // Disable stencil for portal world rendering (frame graph doesn't know about it)
        GL11.glDisable(GL_STENCIL_TEST);

        // Query current depth at a test pixel to verify depth was cleared in portal area
        {
            float[] depthVal = new float[1];
            int testX = client().getWindow().getWidth() / 2;
            int testY = client().getWindow().getHeight() / 2;
            GL11.glReadPixels(testX, testY, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depthVal);
            org.slf4j.LoggerFactory.getLogger("ImmPtl StencilDebug").info(
                "[PortalFlow] PRE-RENDER depthAtCenter={} skipFrameGraphClear about to be set to true",
                depthVal[0]
            );
        }

        // Skip the frame graph's clear so the outer world pixels are preserved
        skipFrameGraphClear = true;
        org.slf4j.LoggerFactory.getLogger("ImmPtl StencilDebug").info(
            "[PortalFlow] skipFrameGraphClear=TRUE, calling renderPortalContent"
        );
        try {
            renderPortalContent(portal);
        } finally {
            skipFrameGraphClear = false;
            org.slf4j.LoggerFactory.getLogger("ImmPtl StencilDebug").info(
                "[PortalFlow] skipFrameGraphClear=FALSE, renderPortalContent done"
            );
        }

        // Check depth again after portal render
        {
            float[] depthVal = new float[1];
            int testX = client().getWindow().getWidth() / 2;
            int testY = client().getWindow().getHeight() / 2;
            GL11.glReadPixels(testX, testY, 1, 1, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depthVal);
            org.slf4j.LoggerFactory.getLogger("ImmPtl StencilDebug").info(
                "[PortalFlow] POST-RENDER depthAtCenter={}", depthVal[0]
            );
        }

        PortalRendering.popPortalLayer();

        // Restore stencil and depth state
        GL11.glEnable(GL_STENCIL_TEST);
        setStencilStateForWorldRendering();
        GlStateManager._enableDepthTest();
    }

    @Override
    public void renderPortalInEntityRenderer(Portal portal) {
        //nothing
    }

    private void renderPortalViewAreaToStencil(
        Portal portal, Matrix4f modelView
    ) {
        int outerPortalStencilValue = PortalRendering.getPortalLayer();

        GL11.glStencilFunc(GL_EQUAL, outerPortalStencilValue, 0xFF);
        GL11.glStencilOp(GL_KEEP, GL_KEEP, GL_INCR);
        GL11.glStencilMask(0xFF);

        FrontClipping.updateInnerClipping(modelView);

        ViewAreaRenderer.renderPortalArea(
            portal, Vec3.ZERO,
            modelView,
            new Matrix4f(),
            true, true,
            true, true
        );
    }

    private void clearDepthOfThePortalViewArea(
        Portal portal
    ) {
        GlStateManager._enableDepthTest();
        GlStateManager._depthMask(true);

        setStencilStateForWorldRendering();

        GL11.glColorMask(false, false, false, false);

        int originalDepthFunc = GL11.glGetInteger(GL_DEPTH_FUNC);

        GL11.glDepthFunc(GL_ALWAYS);
        GL11.glDepthRange(1, 1);

        MyRenderHelper.renderScreenTriangle();

        GL11.glColorMask(true, true, true, true);
        GL11.glDepthFunc(originalDepthFunc);
        GL11.glDepthRange(0, 1);
    }

    protected void restoreDepthOfPortalViewArea(
        Portal portal, Matrix4f modelView,
        int portalStencilValue
    ) {
        setStencilLimitation(portalStencilValue);

        int originalDepthFunc = GL11.glGetInteger(GL_DEPTH_FUNC);

        GL11.glDepthFunc(GL_ALWAYS);

        ViewAreaRenderer.renderPortalArea(
            portal, Vec3.ZERO,
            modelView,
            new Matrix4f(),
            false, false,
            true,
            true
        );

        GL11.glDepthFunc(originalDepthFunc);
    }

    public static void clampStencilValue(
        int maximumValue
    ) {
        GlStateManager._depthMask(true);

        GL11.glStencilFunc(GL_LESS, maximumValue, 0xFF);
        GL11.glStencilOp(GL_KEEP, GL_REPLACE, GL_REPLACE);

        GL11.glDepthMask(false);
        GL11.glColorMask(false, false, false, false);

        GlStateManager._disableDepthTest();

        MyRenderHelper.renderScreenTriangle();

        GL11.glDepthMask(true);
        GL11.glColorMask(true, true, true, true);

        GlStateManager._enableDepthTest();
    }

    private void setStencilStateForWorldRendering() {
        int thisPortalStencilValue = PortalRendering.getPortalLayer();
        setStencilLimitation(thisPortalStencilValue);
    }

    public static void setStencilLimitation(int stencilValue) {
        GL11.glStencilFunc(GL_EQUAL, stencilValue, 0xFF);
        GL11.glStencilOp(GL_KEEP, GL_KEEP, GL_KEEP);
    }

    public static boolean shouldSkipRenderingInsideFuseViewPortal(Portal portal) {
        if (!PortalRendering.isRendering()) {
            return false;
        }

        Portal renderingPortal = PortalRendering.getRenderingPortal();

        if (!renderingPortal.isFuseView()) {
            return false;
        }

        Vec3 cameraPos = CHelper.getCurrentCameraPos();

        Vec3 transformedCameraPos = portal
            .transformPoint(renderingPortal.transformPoint(cameraPos));

        return cameraPos.distanceToSqr(transformedCameraPos) < 0.1;
    }
}
