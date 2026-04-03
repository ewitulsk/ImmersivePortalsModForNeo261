package qouteall.imm_ptl.core.mixin.client.render;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.ducks.IECamera;
import qouteall.imm_ptl.core.render.CrossPortalEntityRenderer;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;

@Mixin(Camera.class)
public abstract class MixinCamera implements IECamera {
//    private static float lastClipSpaceResult = 1;
    
    @Shadow
    private Vec3 position;
    @Shadow @Final private BlockPos.MutableBlockPos blockPosition;
    @Shadow
    private net.minecraft.world.level.Level level;
    @Shadow
    private Entity entity;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f panoramicForwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow private float roll;
    @Shadow @Final private Quaternionf rotation;
    @Shadow private boolean detached;
    @Shadow
    private float eyeHeight;
    @Shadow
    private float eyeHeightOld;
    @Shadow private boolean initialized;
    @Shadow @Final private Projection projection;
    @Shadow private Frustum cullFrustum;
    @Shadow private Frustum capturedFrustum;
    @Shadow boolean captureFrustum;
    @Shadow @Final private Matrix4f cachedViewRotMatrix;
    @Shadow @Final private Matrix4f cachedViewRotProjMatrix;
    @Shadow private long lastProjectionVersion;
    @Shadow private int matrixPropertiesDirty;
    @Shadow private float fovModifier;
    @Shadow private float oldFovModifier;
    @Shadow private float fov;
    @Shadow private float hudFov;
    @Shadow private float depthFar;
    @Shadow private boolean isPanoramicMode;
    @Shadow @Final private EnvironmentAttributeProbe attributeProbe;

    @Shadow
    protected abstract void setPosition(Vec3 vec3d_1);

    // MC 26.1: setup(BlockGetter, Entity, boolean, boolean, float) removed
    // Camera now uses update(DeltaTracker) for setup
    @Inject(
        method = "update",
        at = @At("RETURN")
    )
    private void onUpdateFinished(CallbackInfo ci) {
        Camera this_ = (Camera) (Object) this;
        WorldRenderInfo.adjustCameraPos(this_);
    }
    
    @Inject(
        method = "Lnet/minecraft/client/Camera;getFluidInCamera()Lnet/minecraft/world/level/material/FogType;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void getSubmergedFluidState(CallbackInfoReturnable<FogType> cir) {
        if (PortalRendering.isRendering()) {
            cir.setReturnValue(FogType.NONE);
            cir.cancel();
        }
    }
    
//    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
//    private void onGetMaxZoomHead(float f, CallbackInfoReturnable<Float> cir) {
//        if (PortalRendering.isRendering()) {
//            cir.setReturnValue(lastClipSpaceResult);
//            cir.cancel();
//        }
//    }
//
//    // TODO using global variable to pass may be problematic when multiple camera objects are used
//    @Inject(method = "getMaxZoom", at = @At("RETURN"), cancellable = true)
//    private void onGetMaxZoomReturn(float f, CallbackInfoReturnable<Float> cir) {
//        lastClipSpaceResult = cir.getReturnValue();
//    }
    
    // to let the player be rendered when rendering portal
    @Inject(method = "Lnet/minecraft/client/Camera;isDetached()Z", at = @At("HEAD"), cancellable = true)
    private void onIsThirdPerson(CallbackInfoReturnable<Boolean> cir) {
        if (CrossPortalEntityRenderer.shouldRenderPlayerDefault()) {
            cir.setReturnValue(true);
        }
    }
    
    @Override
    public void ip_resetState(Vec3 pos, ClientLevel currWorld) {
        setPosition(pos);
        level = currWorld;
    }

    @Override
    public void ip_copyStateFrom(Camera otherCamera) {
        MixinCamera other = (MixinCamera) (Object) otherCamera;
        
        position = other.position;
        blockPosition.set(other.blockPosition);
        level = other.level;
        entity = other.entity;
        forwards.set(other.forwards);
        panoramicForwards.set(other.panoramicForwards);
        up.set(other.up);
        left.set(other.left);
        xRot = other.xRot;
        yRot = other.yRot;
        roll = other.roll;
        rotation.set(other.rotation);
        detached = other.detached;
        eyeHeight = other.eyeHeight;
        eyeHeightOld = other.eyeHeightOld;
        initialized = other.initialized;
        cullFrustum = new Frustum(other.cullFrustum);
        capturedFrustum = other.capturedFrustum != null ? new Frustum(other.capturedFrustum) : null;
        captureFrustum = other.captureFrustum;
        cachedViewRotMatrix.set(other.cachedViewRotMatrix);
        cachedViewRotProjMatrix.set(other.cachedViewRotProjMatrix);
        lastProjectionVersion = other.lastProjectionVersion;
        matrixPropertiesDirty = other.matrixPropertiesDirty;
        fovModifier = other.fovModifier;
        oldFovModifier = other.oldFovModifier;
        fov = other.fov;
        hudFov = other.hudFov;
        depthFar = other.depthFar;
        isPanoramicMode = other.isPanoramicMode;
        
        if (other.projection.fov() != 0.0F) {
            projection.setupPerspective(
                other.projection.zNear(),
                other.projection.zFar(),
                other.projection.fov(),
                other.projection.width(),
                other.projection.height()
            );
        }
        else {
            projection.setupOrtho(
                other.projection.zNear(),
                other.projection.zFar(),
                other.projection.width(),
                other.projection.height(),
                other.projection.invertY()
            );
        }
        
        attributeProbe.reset();
        if (level != null) {
            attributeProbe.tick(level, position);
        }
    }
    
    @Override
    public float ip_getCameraY() {
        return eyeHeight;
    }
    
    @Override
    public float ip_getLastCameraY() {
        return eyeHeightOld;
    }
    
    @Override
    public void ip_setCameraY(float cameraY_, float lastCameraY_) {
        eyeHeight = cameraY_;
        eyeHeightOld = lastCameraY_;
    }
    
    @Override
    public void portal_setPos(Vec3 pos) {
        setPosition(pos);
    }
    
    @Override
    public void portal_setFocusedEntity(Entity arg) {
        entity = arg;
    }
}
