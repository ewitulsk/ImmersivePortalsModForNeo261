package qouteall.imm_ptl.core.mixin.client.multiworld_awareness;

import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.context_management.FogRendererContext;

@Mixin(value = FogRenderer.class, priority = 1100)
public class MixinFogRenderer {

    static {
        FogRendererContext.copyContextFromObject = context -> {
            context.red = FogRendererContext.currentFogColor.x();
            context.green = FogRendererContext.currentFogColor.y();
            context.blue = FogRendererContext.currentFogColor.z();
        };

        FogRendererContext.copyContextToObject = context -> {
            FogRendererContext.currentFogColor.set(context.red, context.green, context.blue, 1.0F);
        };

        FogRendererContext.getCurrentFogColor =
            () -> new Vec3(
                FogRendererContext.currentFogColor.x(),
                FogRendererContext.currentFogColor.y(),
                FogRendererContext.currentFogColor.z()
            );

        FogRendererContext.init();
    }

    @Inject(method = "updateBuffer(Lnet/minecraft/client/renderer/fog/FogData;)V", at = @At("HEAD"))
    private void onUpdateBuffer(FogData fogData, CallbackInfo ci) {
        FogRendererContext.currentFogColor.set(fogData.color);
    }
}
