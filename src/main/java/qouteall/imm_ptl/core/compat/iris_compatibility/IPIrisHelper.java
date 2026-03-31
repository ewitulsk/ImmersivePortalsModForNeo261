package qouteall.imm_ptl.core.compat.iris_compatibility;

import com.mojang.blaze3d.pipeline.RenderTarget;

// Stubbed for 26.1: RenderTarget no longer uses OpenGL framebuffer objects directly.
// The old API (frameBufferId, unbindWrite, getDepthTextureId, getColorTextureId) is gone.
// These methods are kept as no-ops for compilation compatibility.

public class IPIrisHelper {

    public static void copyDepthStencil(
        RenderTarget from, RenderTarget to,
        boolean copyDepth, boolean copyStencil
    ) {
        // Stubbed: RenderTarget no longer exposes OpenGL framebuffer IDs in 26.1.
        // The old implementation used glBlitFramebuffer which requires frameBufferId.
        // Use RenderTarget.copyDepthFrom() for depth copies if needed.
    }

    public static void newCopyDepthStencil(
        RenderTarget from, RenderTarget to
    ) {
        // Stubbed: RenderTarget.getDepthTextureId() no longer exists in 26.1.
        // Use RenderTarget.copyDepthFrom() if depth copy is needed.
        from.copyDepthFrom(from);
    }

    public static void copyColor(
        RenderTarget from, RenderTarget to
    ) {
        // Stubbed: RenderTarget.getColorTextureId() no longer exists in 26.1.
    }

}
