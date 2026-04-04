package qouteall.imm_ptl.core.compat.iris_compatibility;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.apache.commons.lang3.Validate;
import org.joml.Matrix4f;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.IPCGlobal;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.IPMcHelper;
import qouteall.imm_ptl.core.compat.IPPortingLibCompat;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalRenderInfo;
import qouteall.imm_ptl.core.render.MyGameRenderer;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.SecondaryFrameBuffer;
import qouteall.imm_ptl.core.render.ViewAreaRenderer;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.RenderStates;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;
import qouteall.imm_ptl.core.render.renderer.PortalRenderer;

import java.util.List;

/**
 * Iris portal renderer - stubbed for 26.1 since Iris is not available.
 * The old OpenGL-based framebuffer operations (bindWrite, frameBufferId, glBlitFramebuffer, etc.)
 * are no longer available in the new GPU abstraction layer of MC 26.1.
 * This class compiles but will not function correctly until Iris is ported.
 */
public class IrisPortalRenderer extends PortalRenderer {
    public static final IrisPortalRenderer instance = new IrisPortalRenderer();

    private boolean portalRenderingNeeded = false;
    private boolean nextFramePortalRenderingNeeded = false;

    IrisPortalRenderer() {
        NeoForge.EVENT_BUS.addListener(IPGlobal.PreGameRenderEvent.class, preGameRenderEvent -> {
            updateNeedsPortalRendering();
        });
    }

    @Override
    public boolean replaceFrameBufferClearing() {
        return false;
    }

    @Override
    public void prepareRendering() {
        Validate.isTrue(!PortalRendering.isRendering());

        IPCGlobal.useSeparatedStencilFormat = !IPMcHelper.isNvidiaVideocard();

        // Stubbed: old framebuffer operations are not available in 26.1's GPU abstraction
    }

    private void updateNeedsPortalRendering() {
        portalRenderingNeeded = nextFramePortalRenderingNeeded;
        nextFramePortalRenderingNeeded = false;
    }

    @Override
    public void onBeforeHandRendering(Matrix4f modelView) {
        doMainRenderings(modelView);
    }

    private void doMainRenderings(Matrix4f modelView) {
        CHelper.checkGlError();

        int portalLayer = PortalRendering.getPortalLayer();

        renderPortals(modelView);

        if (portalLayer == 0) {
            finish();
        }
    }

    @Override
    public void onHandRenderingEnded() {
    }

    @Override
    public void onBeforeTranslucentRendering(Matrix4f modelView) {
    }

    @Override
    public void onAfterTranslucentRendering(Matrix4f modelView) {
    }

    @Override
    public void finishRendering() {
    }

    private void finish() {
        if (RenderStates.getRenderedPortalNum() == 0) {
            return;
        }

        if (!portalRenderingNeeded) {
            return;
        }

        CHelper.checkGlError();
    }

    protected void doRenderPortal(Portal portal, Matrix4f modelView) {
        nextFramePortalRenderingNeeded = true;

        if (!portalRenderingNeeded) {
            return;
        }

        // Stubbed: stencil-based rendering not available in 26.1's GPU abstraction
        // The old OpenGL framebuffer blit / stencil operations are removed.

        PortalRendering.pushPortalLayer(portal);

        renderPortalContent(portal);

        PortalRendering.popPortalLayer();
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

    protected void renderPortals(Matrix4f modelView) {
        List<Portal> portalsToRender = getPortalsToRender(modelView);

        for (Portal portal : portalsToRender) {
            doRenderPortal(portal, modelView);
        }
    }
}
