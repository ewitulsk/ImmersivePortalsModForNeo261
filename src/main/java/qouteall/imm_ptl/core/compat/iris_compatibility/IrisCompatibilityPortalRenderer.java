package qouteall.imm_ptl.core.compat.iris_compatibility;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.compat.IPPortingLibCompat;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalRenderInfo;
import qouteall.imm_ptl.core.render.MyGameRenderer;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.SecondaryFrameBuffer;
import qouteall.imm_ptl.core.render.ViewAreaRenderer;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;
import qouteall.imm_ptl.core.render.renderer.PortalRenderer;

import java.util.List;

/**
 * Iris compatibility portal renderer - stubbed for 26.1 since Iris is not available.
 * The old OpenGL-based framebuffer operations (bindWrite, frameBufferId, etc.)
 * are no longer available in the new GPU abstraction layer of MC 26.1.
 * This class compiles but will not function correctly until Iris is ported.
 */
public class IrisCompatibilityPortalRenderer extends PortalRenderer {

    public static final IrisCompatibilityPortalRenderer instance = new IrisCompatibilityPortalRenderer(false);
    public static final IrisCompatibilityPortalRenderer debugModeInstance =
        new IrisCompatibilityPortalRenderer(true);

    // TODO figure out why this field existed in old versions
    private Matrix4f passingModelView = new Matrix4f();

    public boolean isDebugMode;

    public IrisCompatibilityPortalRenderer(boolean isDebugMode) {
        this.isDebugMode = isDebugMode;
    }

    @Override
    public boolean replaceFrameBufferClearing() {
        // Stubbed: bindWrite no longer exists on RenderTarget in 26.1
        return false;
    }

    @Override
    public void onBeforeTranslucentRendering(Matrix4f modelView) {
        if (PortalRendering.isRendering()) {
            return;
        }

        passingModelView = modelView;
    }

    @Override
    public void onAfterTranslucentRendering(Matrix4f modelView) {
    }

    @Override
    public void finishRendering() {
    }

    @Override
    public void prepareRendering() {
        // Stubbed: old framebuffer operations not available in 26.1
    }

    protected void doRenderPortal(Portal portal, Matrix4f modelView) {
        if (PortalRendering.isRendering()) {
            // this renderer only supports one-layer portal
            return;
        }

        PortalRendering.pushPortalLayer(portal);

        renderPortalContent(portal);

        PortalRendering.popPortalLayer();

        CHelper.enableDepthClamp();
        CHelper.disableDepthClamp();
    }

    @Override
    public void invokeWorldRendering(
        WorldRenderInfo worldRenderInfo
    ) {
        MyGameRenderer.renderWorldNew(
            worldRenderInfo,
            Runnable::run
        );
    }

    @Override
    public void renderPortalInEntityRenderer(Portal portal) {
    }

    @Override
    public void onBeforeHandRendering(Matrix4f modelView) {
        if (PortalRendering.isRendering()) {
            return;
        }

        CHelper.checkGlError();

        renderPortals(passingModelView);

        CHelper.checkGlError();
    }

    @Override
    public void onHandRenderingEnded() {
    }

    protected void renderPortals(Matrix4f modelView) {
        List<Portal> portalsToRender = getPortalsToRender(modelView);

        for (Portal portal : portalsToRender) {
            doRenderPortal(portal, modelView);
        }
    }
}
