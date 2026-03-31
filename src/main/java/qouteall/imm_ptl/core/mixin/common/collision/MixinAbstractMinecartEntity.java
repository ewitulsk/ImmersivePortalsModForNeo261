package qouteall.imm_ptl.core.mixin.common.collision;

import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import org.spongepowered.asm.mixin.Mixin;

// lerpTo was removed in MC 26.1; position interpolation is now handled
// by MixinLivingEntity_C targeting Entity.moveOrInterpolateTo
@Mixin(AbstractMinecart.class)
public class MixinAbstractMinecartEntity {
}
