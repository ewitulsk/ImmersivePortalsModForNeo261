package qouteall.imm_ptl.core.mixin.client.render.shader;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * In MC 26.1, core shaders and ShaderInstance are removed.
 * The old reloadShaders/shaders map no longer exists.
 * Custom rendering now uses RenderPipeline definitions (see IPRenderPipelines).
 * This mixin is kept as an empty stub for now.
 */
@Mixin(GameRenderer.class)
public class MixinGameRenderer_Shaders {
}
