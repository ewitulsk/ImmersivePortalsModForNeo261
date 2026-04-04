package qouteall.imm_ptl.core.mixin.client.render.isometric;

import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.render.TransformationManager;

// MC 26.1: getProjectionMatrix removed from GameRenderer
// Projection matrices are now managed via CameraRenderState and GPU buffer slices
@Mixin(GameRenderer.class)
public class MixinGameRenderer_Isometric {
    // Isometric view needs reimplementation for MC 26.1
}
