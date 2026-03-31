package qouteall.imm_ptl.peripheral.mixin.client.alternate_dimension;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Prevents alternate dimensions (chaos biome, etc.) from having dark fog
 * when viewed from the overworld. In MC 26.1, fog color computation moved
 * from the static {@code setupColor} to the instance method {@code computeFogColor}.
 * The void darkness factor uses {@code camera.position().y} to darken the fog
 * near the void; for alternate dimensions we clamp Y to at least 32 to avoid
 * unwanted darkness.
 */
@Mixin(FogRenderer.class)
public class MixinFogRenderer_A_CVB {

    @Redirect(
        method = "computeFogColor",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;position()Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private Vec3 redirectCameraGetPos(Camera camera) {
        ClientLevel world = Minecraft.getInstance().level;
        // TODO @Nick1st - DynDim removal: AlternateDimensions.isAlternateDimension check disabled
        // When alternate dimension detection is re-enabled, uncomment and use:
        // if (world != null && AlternateDimensions.isAlternateDimension(world)) {
        //     return new Vec3(camera.position().x, Math.max(32.0, camera.position().y), camera.position().z);
        // }
        return camera.position();
    }
}
