package qouteall.imm_ptl.core.mixin.client.render.optimization;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.render.context_management.CloudContext;
import qouteall.imm_ptl.core.render.context_management.RenderStates;

/**
 * Optimizes cloud rendering when rendering through portals.
 * In MC 26.1, cloud rendering is handled by {@link CloudRenderer} which maintains
 * internal state for mesh caching ({@code prevCellX}, {@code prevCellZ}, etc.).
 * When rendering through portals into different dimensions, we save and restore
 * this state so each dimension can reuse its cached cloud mesh without rebuilding.
 */
@Mixin(CloudRenderer.class)
public abstract class MixinLevelRenderer_Clouds {

    @Shadow
    private boolean needsRebuild;

    @Shadow
    private int prevCellX;

    @Shadow
    private int prevCellZ;

    @Inject(
        method = "render",
        at = @At("HEAD")
    )
    private void onBeginRenderClouds(
        int color, CloudStatus cloudStatus, float bottomY, int range,
        Vec3 cameraPosition, long gameTime, float partialTicks,
        CallbackInfo ci
    ) {
        if (RenderStates.getRenderedPortalNum() == 0) {
            return;
        }

        if (IPGlobal.cloudOptimization) {
            ip_onBeginCloudRendering();
        }
    }

    @Inject(
        method = "render",
        at = @At("RETURN")
    )
    private void onEndRenderClouds(
        int color, CloudStatus cloudStatus, float bottomY, int range,
        Vec3 cameraPosition, long gameTime, float partialTicks,
        CallbackInfo ci
    ) {
        if (RenderStates.getRenderedPortalNum() == 0) {
            return;
        }

        if (IPGlobal.cloudOptimization) {
            ip_onEndCloudRendering();
        }
    }

    @Unique
    private void ip_yieldCloudContext(CloudContext context) {
        context.lastCloudsBlockX = prevCellX;
        context.lastCloudsBlockY = 0;
        context.lastCloudsBlockZ = prevCellZ;
        context.cloudColor = Vec3.ZERO;

        needsRebuild = true;
    }

    @Unique
    private void ip_loadCloudContext(CloudContext context) {
        prevCellX = context.lastCloudsBlockX;
        prevCellZ = context.lastCloudsBlockZ;
    }

    @Unique
    private void ip_onBeginCloudRendering() {
        @Nullable CloudContext context = CloudContext.findAndTakeContext(
            prevCellX, 0, prevCellZ,
            RenderStates.originalPlayerDimension,
            Vec3.ZERO
        );

        if (context != null) {
            ip_loadCloudContext(context);
        }
    }

    @Unique
    private void ip_onEndCloudRendering() {
        if (!needsRebuild) {
            final CloudContext newContext = new CloudContext();
            ip_yieldCloudContext(newContext);
            newContext.dimension = RenderStates.originalPlayerDimension;
            CloudContext.appendContext(newContext);
        }
    }
}
