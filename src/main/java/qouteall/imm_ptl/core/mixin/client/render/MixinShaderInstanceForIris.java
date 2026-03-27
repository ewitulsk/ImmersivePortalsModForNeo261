package qouteall.imm_ptl.core.mixin.client.render;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * In MC 26.1, ShaderInstance and Program classes are removed.
 * The getOrCreate/Program.Type.getPrograms() API no longer exists.
 * This mixin previously avoided reusing other dimensions' program in cache for Iris.
 * With the new render pipeline system, this is no longer needed.
 * Targeting GameRenderer as a valid existing class to keep the mixin file loadable.
 */
@Mixin(GameRenderer.class)
public class MixinShaderInstanceForIris {
}
