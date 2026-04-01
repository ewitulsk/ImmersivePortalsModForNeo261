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

        net.minecraft.util.profiling.Profiler.get().push("render_view_area");

        // MC 26.1: Bypass occlusion query — it doesn't work correctly with the new
        // GPU pipeline. Always render the portal if it passed frustum culling.
        renderPortalViewAreaToStencil(portal, modelView);
        boolean anySamplePassed = true;

        net.minecraft.util.profiling.Profiler.get().pop();

        if (!anySamplePassed) {
            setStencilStateForWorldRendering();
            return;
        }

        PortalRendering.pushPortalLayer(portal);

        int thisPortalStencilValue = outerPortalStencilValue + 1;

        if (!portal.isFuseView()) {
            net.minecraft.util.profiling.Profiler.get().push("clear_depth_of_view_area");
            clearDepthOfThePortalViewArea(portal);
            net.minecraft.util.profiling.Profiler.get().pop();
        }

        // MC 26.1: The frame graph clears the stencil buffer during renderLevel(),
        // so stencil-based clipping cannot work with the current approach.
        // Disable stencil for now so the portal world at least renders.
        // TODO: Implement portal clipping via secondary framebuffer or scissor test
        GL11.glDisable(GL11.GL_STENCIL_TEST);

        // Log player position, portal origin/dest, and computed camera pos
        {
            Vec3 playerPos = client().gameRenderer.getMainCamera().position();
            Vec3 portalOrigin = portal.getOriginPos();
            Vec3 portalDest = portal.getDestPos();
            Vec3 computedCamPos = PortalRendering.getRenderingCameraPos();
            org.slf4j.LoggerFactory.getLogger("ImmPtlStencil").info(
                "[ImmPtl StencilDebug] CAMERA: playerPos={} portalOrigin={} portalDest={} computedCamPos={} scale={}",
                playerPos, portalOrigin, portalDest, computedCamPos, portal.getScale()
            );
        }

        renderPortalContent(portal);
        // Log what the fog color was — if it's (0,0,0) the entire nether view is just fog
        {
            var fogData = client().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState.fogData;
            var camPos = client().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState.pos;
            org.slf4j.LoggerFactory.getLogger("ImmPtlStencil").info(
                "[ImmPtl StencilDebug] POST-RENDER fogColor={} fogStart={} fogEnd={} camPos={}",
                fogData != null ? fogData.color : "null",
                fogData != null ? fogData.environmentalStart : "null",
                fogData != null ? fogData.environmentalEnd : "null",
                camPos
            );
        }

        PortalRendering.popPortalLayer();

        if (!portal.isFuseView()) {
            restoreDepthOfPortalViewArea(portal, modelView, thisPortalStencilValue);
        }

        clampStencilValue(outerPortalStencilValue);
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
