package qouteall.imm_ptl.core.mixin.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import org.spongepowered.asm.mixin.Mixin;

// In MC 26.1, setShaderFogStart/setShaderFogEnd were removed from RenderSystem.
// Fog is now managed via FogRenderer instance methods and the rendering pipeline.
@Mixin(value = RenderSystem.class, remap = false)
public class MixinRenderSystem_Fog {
}
