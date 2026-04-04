package qouteall.imm_ptl.core.compat.iris_compatibility;

// Disabled: Iris doesn't have a 26.1 version yet
// This renderer requires Iris to function. Stubbed out for 26.1 compatibility.

import com.mojang.blaze3d.opengl.GlStateManager;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import qouteall.imm_ptl.core.compat.IPPortingLibCompat;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalRenderInfo;
import qouteall.imm_ptl.core.render.FrontClipping;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.ViewAreaRenderer;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;
import qouteall.imm_ptl.core.render.renderer.PortalRenderer;
import qouteall.imm_ptl.core.render.renderer.RendererUsingStencil;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_ALWAYS;
import static org.lwjgl.opengl.GL11.GL_DEPTH_FUNC;
import static org.lwjgl.opengl.GL11.GL_EQUAL;
import static org.lwjgl.opengl.GL11.GL_INCR;
import static org.lwjgl.opengl.GL11.GL_KEEP;
import static org.lwjgl.opengl.GL11.GL_LESS;
import static org.lwjgl.opengl.GL11.GL_REPLACE;
import static org.lwjgl.opengl.GL11.GL_STENCIL_TEST;

// Iris now use the vanilla framebuffer's depth texture and support stencil
// So a better portal rendering method for forward-shading shaders is possible
// NOTE: Disabled for 26.1 - Iris not available
public class ExperimentalIrisPortalRenderer extends PortalRenderer {
    public static final ExperimentalIrisPortalRenderer instance = new ExperimentalIrisPortalRenderer();

    public static void init() {
        // Disabled: Iris doesn't have a 26.1 version yet
    }

    @Override
    public boolean replaceFrameBufferClearing() {
        boolean skipClearing = PortalRendering.isRendering();
        return skipClearing;
    }

    @Override
    public void onBeforeTranslucentRendering(Matrix4f modelView) {
    }

    @Override
    public void onBeginIrisTranslucentRendering(Matrix4f modelView) {
        // Disabled: Iris doesn't have a 26.1 version yet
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
        // Stubbed: RenderTarget no longer has bindWrite in 26.1
        // The old code called:
        //   client().getMainRenderTarget().bindWrite(false);

        GL11.glClearStencil(0);
        GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);

        GlStateManager._enableDepthTest();
        GL11.glEnable(GL_STENCIL_TEST);
    }

    @Override
    public void finishRendering() {
        myFinishRendering();
    }

    protected void restoreDepthOfPortalViewArea(
        Portal portal, Matrix4f modelView
    ) {
        // Stubbed: RenderTarget no longer has bindWrite in 26.1

        setStencilStateForWorldRendering();

        int originalDepthFunc = GL11.glGetInteger(GL_DEPTH_FUNC);

        GL11.glDepthFunc(GL_ALWAYS);

        ViewAreaRenderer.renderPortalArea(
            portal, Vec3.ZERO,
            modelView,
            new Matrix4f(), // stubbed: RenderSystem.getProjectionMatrix() removed in 26.1
            false,
            false,
            true,
            true
        );

        GL11.glDepthFunc(originalDepthFunc);
    }

    @Override
    public void invokeWorldRendering(WorldRenderInfo worldRenderInfo) {
        // Disabled: Iris doesn't have a 26.1 version yet
        // Original code used Iris pipeline APIs here
        super.invokeWorldRendering(worldRenderInfo);
    }

    protected void doPortalRendering(Matrix4f modelView) {
        GlStateManager._enableDepthTest();
        GlStateManager._depthMask(true);

        net.minecraft.util.profiling.Profiler.get().popPush("render_portal_total");
        renderPortals(modelView);
    }

    private void myFinishRendering() {
        GL11.glStencilFunc(GL_ALWAYS, 2333, 0xFF);
        GL11.glStencilOp(GL_KEEP, GL_KEEP, GL_KEEP);

        GL11.glDisable(GL_STENCIL_TEST);
        GlStateManager._enableDepthTest();
    }

    protected void renderPortals(Matrix4f modelView) {
        List<Portal> portalsToRender = getPortalsToRender(modelView);
        List<Portal> reallyRenderedPortals = new ArrayList<>();

        for (Portal portal : portalsToRender) {
            boolean reallyRendered = doRenderPortal(portal, modelView);

            if (reallyRendered) {
                reallyRenderedPortals.add(portal);
            }
        }

        setStencilStateForWorldRendering();

        for (Portal reallyRenderedPortal : reallyRenderedPortals) {
            if (!reallyRenderedPortal.isFuseView()) {
                renderPortalViewAreaToStencil(reallyRenderedPortal, modelView);
            }
        }

        setStencilStateForWorldRendering();
    }

    private boolean doRenderPortal(
        Portal portal,
        Matrix4f modelView
    ) {
        if (RendererUsingStencil.shouldSkipRenderingInsideFuseViewPortal(portal)) {
            return false;
        }

        int outerPortalStencilValue = PortalRendering.getPortalLayer();

        net.minecraft.util.profiling.Profiler.get().push("render_view_area");

        boolean anySamplePassed = PortalRenderInfo.renderAndDecideVisibility(portal, () -> {
            renderPortalViewAreaToStencil(portal, modelView);
        });

        net.minecraft.util.profiling.Profiler.get().pop();

        if (!anySamplePassed) {
            setStencilStateForWorldRendering();
            return false;
        }

        PortalRendering.pushPortalLayer(portal);

        int thisPortalStencilValue = outerPortalStencilValue + 1;

        if (!portal.isFuseView()) {
            net.minecraft.util.profiling.Profiler.get().push("clear_depth_of_view_area");
            clearDepthOfThePortalViewArea(portal);
            net.minecraft.util.profiling.Profiler.get().pop();
        }

        setStencilStateForWorldRendering();

        renderPortalContent(portal);

        if (!portal.isFuseView()) {
            restoreDepthOfPortalViewArea(portal, modelView);
        }

        clampStencilValue(outerPortalStencilValue);

        PortalRendering.popPortalLayer();

        return true;
    }

    public void onAfterIrisDeferredCompositeRendering() {
        int outerPortalStencilValue = PortalRendering.getPortalLayer();
        clampStencilValue(outerPortalStencilValue);

        setStencilStateForWorldRendering();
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
            new Matrix4f(), // stubbed: RenderSystem.getProjectionMatrix() removed in 26.1
            true,
            false,
            true,
            true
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

        GL11.glStencilFunc(GL_EQUAL, thisPortalStencilValue, 0xFF);

        GL11.glStencilOp(GL_KEEP, GL_KEEP, GL_KEEP);
    }
}
