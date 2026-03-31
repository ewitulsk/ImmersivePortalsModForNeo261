package qouteall.imm_ptl.peripheral.mixin.client;

import net.minecraft.client.resources.SplashManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(SplashManager.class)
public class MixinSplashManager_CVB {
    @Shadow
    private List<Component> splashes;

    @Inject(method = "apply(Ljava/util/List;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("RETURN"))
    private void onApply(
        List<Component> list, ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci
    ) {
        // splashes is set to List.copyOf() which is immutable, so wrap in ArrayList
        if (!(splashes instanceof ArrayList)) {
            splashes = new ArrayList<>(splashes);
        }

        Component euclidian = SplashManager.literalSplash("Euclidian!");
        Component slowPortals = SplashManager.literalSplash("Slow acting portals!");

        if (splashes.removeIf(c -> c.getString().equals("Euclidian!"))) {
            splashes.add(SplashManager.literalSplash("Non-Euclidian!"));
        }
        if (splashes.removeIf(c -> c.getString().equals("Slow acting portals!"))) {
            splashes.add(SplashManager.literalSplash("Fast acting portals!"));
            splashes.add(SplashManager.literalSplash("Immersive Portals!"));
        }
    }
}
