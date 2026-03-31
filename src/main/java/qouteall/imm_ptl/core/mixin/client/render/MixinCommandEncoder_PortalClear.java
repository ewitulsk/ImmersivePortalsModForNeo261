package qouteall.imm_ptl.core.mixin.client.render;

import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.textures.GpuTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.renderer.RendererUsingStencil;

/**
 * MC 26.1: Skip the frame graph's clear pass during portal world rendering.
 * When RendererUsingStencil.skipFrameGraphClear is true, the clear pass
 * would destroy the outer world's pixels. We skip it to preserve the
 * stencil-masked rendering.
 */
@Mixin(CommandEncoder.class)
public class MixinCommandEncoder_PortalClear {
    @Inject(
        method = "clearColorAndDepthTextures(Lcom/mojang/blaze3d/textures/GpuTexture;ILcom/mojang/blaze3d/textures/GpuTexture;D)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onClearColorAndDepth(
        GpuTexture colorTexture, int clearColor,
        GpuTexture depthTexture, double clearDepth,
        CallbackInfo ci
    ) {
        if (RendererUsingStencil.skipFrameGraphClear) {
            ci.cancel();
        }
    }
}
