package qouteall.imm_ptl.core.mixin.client;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.ducks.IEEntity;
import qouteall.imm_ptl.core.portal.Portal;

// Target Entity instead of LivingEntity since moveOrInterpolateTo is on Entity
@Mixin(Entity.class)
public class MixinLivingEntity_C {

    // avoid entity position interpolate when crossing portal to the same dimension
    @Inject(
        method = "moveOrInterpolateTo(Lnet/minecraft/world/phys/Vec3;FF)V",
        at = @At("RETURN")
    )
    private void onUpdateTrackedPositionAndAngles(
        Vec3 position,
        float yRot,
        float xRot,
        CallbackInfo ci
    ) {
        Entity this_ = ((Entity) (Object) this);
        if (!IPGlobal.allowClientEntityPosInterpolation) {
            this_.setPos(position);
            return;
        }

        Portal collidingPortal = ((IEEntity) this).ip_getCollidingPortal();
        if (collidingPortal != null) {
            InterpolationHandler interpolation = this_.getInterpolation();
            if (interpolation == null) {
                return;
            }
            Vec3 lerpPos = interpolation.position();

            double dx = this_.getX() - lerpPos.x;
            double dy = this_.getY() - lerpPos.y;
            double dz = this_.getZ() - lerpPos.z;
            if (dx * dx + dy * dy + dz * dz > 4) {
                Vec3 currPos = lerpPos;
                McHelper.setPosAndLastTickPos(
                    this_,
                    currPos,
                    currPos.subtract(McHelper.getWorldVelocity(this_))
                );
                McHelper.updateBoundingBox(this_);
            }
        }
    }
}
