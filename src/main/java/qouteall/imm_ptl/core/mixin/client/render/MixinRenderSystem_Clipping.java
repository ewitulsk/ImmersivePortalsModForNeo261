package qouteall.imm_ptl.core.mixin.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;

/**
 * In MC 26.1, RenderSystem.setShader(Supplier ShaderInstance) is removed.
 * The old per-shader clipping uniform mechanism is no longer needed.
 * Clipping is now handled purely via GL_CLIP_PLANE0 in FrontClipping.
 * This mixin is kept as an empty stub.
 */
@Mixin(value = RenderSystem.class, remap = false)
public class MixinRenderSystem_Clipping {
}
