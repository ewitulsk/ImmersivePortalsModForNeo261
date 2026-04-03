package qouteall.imm_ptl.core.mixin.client.render;

import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import qouteall.imm_ptl.core.render.renderer.RendererUsingStencil;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * MC 26.1: Skip the frame graph's clear operations during portal world rendering.
 * The frame graph clears via two mechanisms:
 * 1. createRenderPass() with clearColor/clearDepth parameters (inline clear)
 * 2. clearColorAndDepthTextures() (explicit clear)
 * Both must be intercepted.
 */
@Mixin(CommandEncoder.class)
public class MixinCommandEncoder_PortalClear {

    /**
     * Intercept createRenderPass and strip clear values when rendering portal worlds.
     * This is the primary clear mechanism used by the frame graph.
     */
    private static int clearSkipCount = 0;
    private static int clearPassCount = 0;

    @ModifyArgs(
        method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/CommandEncoderBackend;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPassBackend;"
        )
    )
    private void onCreateRenderPass(Args args) {
        clearPassCount++;
        if (RendererUsingStencil.skipFrameGraphClear) {
            OptionalInt oldColor = (OptionalInt) args.get(2);
            OptionalDouble oldDepth = (OptionalDouble) args.get(4);
            clearSkipCount++;
            if (clearSkipCount % 60 == 1) {
                org.slf4j.LoggerFactory.getLogger("ImmPtl StencilDebug").info(
                    "[ClearDebug] SKIPPING createRenderPass clear #{} colorPresent={} depthPresent={}",
                    clearSkipCount, oldColor.isPresent(), oldDepth.isPresent()
                );
            }
            args.set(2, OptionalInt.empty());
            args.set(4, OptionalDouble.empty());
        }
    }

    /**
     * Intercept explicit clear calls (fallback mechanism).
     */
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

    @Inject(
        method = "clearColorTexture",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onClearColor(GpuTexture colorTexture, int clearColor, CallbackInfo ci) {
        if (RendererUsingStencil.skipFrameGraphClear) {
            ci.cancel();
        }
    }

    @Inject(
        method = "clearDepthTexture",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onClearDepth(GpuTexture depthTexture, double clearDepth, CallbackInfo ci) {
        if (RendererUsingStencil.skipFrameGraphClear) {
            ci.cancel();
        }
    }
}
