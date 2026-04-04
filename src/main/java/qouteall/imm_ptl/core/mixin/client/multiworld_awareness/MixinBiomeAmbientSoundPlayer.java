package qouteall.imm_ptl.core.mixin.client.multiworld_awareness;

import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import org.spongepowered.asm.mixin.Mixin;

// In MC 26.1, BiomeAmbientSoundsHandler no longer has a biomeManager field.
// Biome data is read from player.level() directly, so the dimension-change
// fix is no longer needed — vanilla code already uses the correct level.
@Mixin(BiomeAmbientSoundsHandler.class)
public class MixinBiomeAmbientSoundPlayer {
}
