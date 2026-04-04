package qouteall.imm_ptl.core.mixin.client.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import qouteall.imm_ptl.core.render.ForceMainThreadRebuild;

@Mixin(LevelRenderer.class)
public class MixinLevelRenderer_ForceMainThreadRebuild {
    // When force main thread rebuild is active, make isDirtyFromPlayer() return true
    // so that rebuildSync becomes true, forcing synchronous section rebuild
    @ModifyExpressionValue(
        method = "compileSections",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;isDirtyFromPlayer()Z"
        )
    )
    private boolean modifyIsDirtyFromPlayer(boolean original) {
        if (ForceMainThreadRebuild.isCurrentFrameForceMainThreadRebuild()) {
            return true;
        }
        return original;
    }
}
