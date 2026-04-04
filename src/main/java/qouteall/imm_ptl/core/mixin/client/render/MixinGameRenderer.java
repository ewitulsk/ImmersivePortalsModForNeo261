package qouteall.imm_ptl.core.mixin.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.Lightmap;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.IPCGlobal;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.ducks.IEGameRenderer;
import qouteall.imm_ptl.core.portal.animation.ClientPortalAnimationManagement;
import qouteall.imm_ptl.core.portal.animation.StableClientTimer;
import qouteall.imm_ptl.core.render.CrossPortalViewRendering;
import qouteall.imm_ptl.core.render.GuiPortalRendering;
import qouteall.imm_ptl.core.render.MyGameRenderer;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.TransformationManager;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.RenderStates;
import qouteall.imm_ptl.core.render.renderer.PortalRenderer;
import qouteall.imm_ptl.core.teleportation.ClientTeleportationManager;
import qouteall.q_misc_util.Helper;

@Mixin(GameRenderer.class)
public abstract class MixinGameRenderer implements IEGameRenderer {
    @Shadow
    @Final
    @Mutable
    private Lightmap lightmap;

    // renderHand field removed in MC 26.1

    @Shadow
    @Final
    @Mutable
    private Camera mainCamera;

    @Shadow
    @Final
    public ItemInHandRenderer itemInHandRenderer;

    @Shadow
    @Final
    private Minecraft minecraft;

    // panoramicMode field removed in MC 26.1 (now on CameraRenderState)

    // resetProjectionMatrix removed in MC 26.1

    // bobView signature changed in MC 26.1 to (CameraRenderState, PoseStack)
    
    @Inject(method = "render", at = @At("HEAD"))
    private void onFarBeforeRendering(
        DeltaTracker deltaTracker, boolean renderWorldIn, CallbackInfo ci
    ) {
        net.minecraft.util.profiling.Profiler.get().push("ip_pre_total_render");
        IPGlobal.PRE_TOTAL_RENDER_TASK_LIST.processTasks();
        net.minecraft.util.profiling.Profiler.get().pop();

        if (minecraft.level == null) {
            return;
        }
        if (!renderWorldIn) { // when respawning, it will runTick and execute rendering
            return;
        }
        net.minecraft.util.profiling.Profiler.get().push("ip_pre_render");
        // Note do not use delta tick. use partial tick.
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        RenderStates.updatePreRenderInfo(partialTick);
        StableClientTimer.update(
            minecraft.level.getGameTime(), partialTick
        );
        // Decrement the portal transition frame skip counter (set in changePlayerDimension).
        if (ClientTeleportationManager.portalTransitionFrameSkip > 0) {
            ClientTeleportationManager.portalTransitionFrameSkip--;
        }

        ClientPortalAnimationManagement.update(); // must update before teleportation
        ClientTeleportationManager.manageTeleportation(false);
        NeoForge.EVENT_BUS.post(new IPGlobal.PreGameRenderEvent());
        if (IPCGlobal.earlyRemoteUpload) {
            MyRenderHelper.earlyRemoteUpload();
        }
        net.minecraft.util.profiling.Profiler.get().pop();
        
        RenderStates.frameIndex++;
    }
    
    //before rendering world (not triggered when rendering portal)
    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"
        )
    )
    private void onBeforeRenderingCenter(
        DeltaTracker deltaTracker, boolean bl, CallbackInfo ci
    ) {
        PortalRenderer.switchToCorrectRenderer();
        
        IPCGlobal.renderer.prepareRendering();
    }
    
    // MC 26.1: After extractLevel() populates the current LevelRenderer's own
    // LevelRenderState, sync critical data into gameRenderState.levelRenderState.
    // Secondary renderers (from IP's dimension system) have separate LevelRenderState
    // objects, but GameRenderer.renderLevel() reads from gameRenderState.levelRenderState.
    @Inject(
        method = "extract",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;extractLevel(Lnet/minecraft/client/DeltaTracker;Lnet/minecraft/client/Camera;F)V",
            shift = At.Shift.AFTER
        )
    )
    private void onAfterExtractLevel(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
        var newLRS = ((qouteall.imm_ptl.core.ducks.IEWorldRenderer) minecraft.levelRenderer).ip_getLevelRenderState();
        var gameLRS = ((GameRenderer) (Object) this).getGameRenderState().levelRenderState;
        if (newLRS != gameLRS) {
            // Sync FROM renderer state → game state (chunks, entities, etc.)
            gameLRS.chunkSectionsToRender = newLRS.chunkSectionsToRender;
            gameLRS.entityRenderStates.clear();
            gameLRS.entityRenderStates.addAll(newLRS.entityRenderStates);
            gameLRS.blockEntityRenderStates.clear();
            gameLRS.blockEntityRenderStates.addAll(newLRS.blockEntityRenderStates);
            gameLRS.haveGlowingEntities = newLRS.haveGlowingEntities;
            gameLRS.blockOutlineRenderState = newLRS.blockOutlineRenderState;
            gameLRS.blockBreakingRenderStates.clear();
            gameLRS.blockBreakingRenderStates.addAll(newLRS.blockBreakingRenderStates);
            gameLRS.gameTime = newLRS.gameTime;
            gameLRS.cloudColor = newLRS.cloudColor;
            gameLRS.cloudHeight = newLRS.cloudHeight;

            // Sync FROM game state → renderer state (camera).
            // LevelRenderer.submitEntities() reads cameraRenderState.pos from
            // this.levelRenderState (the renderer's own copy, not the game's).
            // extractCamera() only writes to the game's cameraRenderState, so the
            // renderer's copy is stale. Share the same object so both sides see
            // the same camera position.
            newLRS.cameraRenderState = gameLRS.cameraRenderState;
        }
    }

    //after rendering world (not triggered when rendering portal)
    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V",
            shift = At.Shift.AFTER
        )
    )
    private void onAfterRenderingCenter(
        DeltaTracker deltaTracker, boolean bl, CallbackInfo ci
    ) {
        IPCGlobal.renderer.finishRendering();
        
        RenderStates.onTotalRenderEnd();
        
        GuiPortalRendering._onGameRenderEnd();
        
        if (IPCGlobal.lateClientLightUpdate) {
            net.minecraft.util.profiling.Profiler.get().push("ip_late_update_light");
            MyRenderHelper.lateUpdateLight();
            net.minecraft.util.profiling.Profiler.get().pop();
        }
    }
    
    //special rendering in third person view
    @Redirect(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"
        )
    )
    private void redirectRenderingWorld(
        GameRenderer gameRenderer, DeltaTracker deltaTracker
    ) {
        // Skip ALL world rendering for a few frames after dimension change.
        // The stale chunkSectionsToRender from the old dimension causes terrain
        // from the wrong dimension to flash on screen. Skipping renderLevel()
        // entirely lets the framebuffer clear (to fog color) show instead —
        // a brief fog-colored fade that's much less jarring than a dimension flash.
        if (ClientTeleportationManager.portalTransitionFrameSkip > 0) {
            return;
        }

        if (CrossPortalViewRendering.renderCrossPortalView()) {
            return;
        }

        gameRenderer.renderLevel(deltaTracker);
    }
    
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void onRenderCenterEnded(
        DeltaTracker deltaTracker, CallbackInfo ci
    ) {
        IPCGlobal.renderer.onHandRenderingEnded();
    }
    
    // In MC 26.1, portal compositing must happen before the hand phase switches to the
    // HUD projection and clears world depth. Rendering portals at the old "before hand"
    // call site causes world-space portal geometry to be drawn with hand-space projection.
    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/Projection;setupPerspective(FFFFF)V"
        )
    )
    private void onBeforeHandRendering(DeltaTracker deltaTracker, CallbackInfo ci) {
        var cameraState = minecraft.gameRenderer.getGameRenderState()
            .levelRenderState.cameraRenderState;
        Matrix4f modelView = new Matrix4f(cameraState.viewRotationMatrix);
        IPCGlobal.renderer.onBeforeHandRendering(modelView);
    }
    
    //resize all world renderers when resizing window
    @Inject(method = "Lnet/minecraft/client/renderer/GameRenderer;resize(II)V", at = @At("RETURN"))
    private void onOnResized(int int_1, int int_2, CallbackInfo ci) {
        if (ClientWorldLoader.getIsInitialized()) {
            ClientWorldLoader.WORLD_RENDERER_MAP.values().stream()
                .filter(
                    worldRenderer -> worldRenderer != minecraft.levelRenderer
                )
                .forEach(
                    worldRenderer -> worldRenderer.resize(int_1, int_2)
                );
        }
    }
    
    private static boolean portal_isRenderingHand = false;

    @Inject(method = "renderItemInHand", at = @At("HEAD"))
    private void onRenderHandBegins(CallbackInfo ci) {
        portal_isRenderingHand = true;
    }

    @Inject(method = "renderItemInHand", at = @At("RETURN"))
    private void onRenderHandEnds(CallbackInfo ci) {
        portal_isRenderingHand = false;
    }
    
    // not using ModifyArgs because ModifyArgs seems broken on Forge
    @ModifyArg(
        method = "bobView",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"),
        index = 0
    )
    private float modifyBobViewTranslateX(float f) {
        if (portal_isRenderingHand) {
            return f;
        }
        else {
            return (float) (f * RenderStates.getViewBobbingOffsetMultiplier());
        }
    }
    
    @ModifyArg(
        method = "bobView",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"),
        index = 1
    )
    private float modifyBobViewTranslateY(float f) {
        if (portal_isRenderingHand) {
            return f;
        }
        else {
            return (float) (f * RenderStates.getViewBobbingOffsetMultiplier());
        }
    }
    
    @ModifyArg(
        method = "bobView",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"),
        index = 2
    )
    private float modifyBobViewTranslateZ(float f) {
        if (portal_isRenderingHand) {
            return f;
        }
        else {
            return (float) (f * RenderStates.getViewBobbingOffsetMultiplier());
        }
    }


//    @Redirect(
//        method = "Lnet/minecraft/client/renderer/GameRenderer;bobView(Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
//        at = @At(
//            value = "INVOKE",
//            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"
//        )
//    )
//    private void redirectBobViewTranslate(PoseStack matrixStack, float x, float y, float z) {
//        if (portal_isRenderingHand) {
//            matrixStack.translate(x, y, z);
//        }
//        else {
//            double multiplier = RenderStates.getViewBobbingOffsetMultiplier();
//            matrixStack.translate(
//                x * multiplier, y * multiplier, z * multiplier
//            );
//        }
//    }
    
    // In MC 26.1, getProjectionMatrix() is removed from GameRenderer.
    // Projection matrices are now managed via GPU buffer slices.
    // This mixin redirect is no longer applicable.
    
    // In MC 26.1, camera rotation is now pre-computed in CameraRenderState.viewRotationMatrix
    // The Matrix4f.rotation(Quaternionfc) call no longer exists in renderLevel
    // Camera transformation is handled elsewhere now
    
    @Override
    public Lightmap ip_getLightmapTextureManager() {
        return lightmap;
    }

    @Override
    public void ip_setLightmapTextureManager(Lightmap manager) {
        lightmap = manager;
    }

    @Override
    public boolean ip_getDoRenderHand() {
        // renderHand field removed in MC 26.1
        return true;
    }

    @Override
    public void ip_setDoRenderHand(boolean doRenderHand) {
        // renderHand field removed in MC 26.1 - no-op
    }

    @Override
    public void ip_setCamera(Camera camera_) {
        mainCamera = camera_;
    }

    @Override
    public void ip_setIsRenderingPanorama(boolean cond) {
        // panoramicMode field removed in MC 26.1 (now on CameraRenderState) - no-op
    }

    @Shadow
    private void extractCamera(DeltaTracker deltaTracker, float worldPartialTicks, float cameraEntityPartialTicks) {}

    @Shadow @Final private net.minecraft.client.renderer.LightmapRenderStateExtractor lightmapRenderStateExtractor;

    @Override
    public void ip_extractCamera(DeltaTracker deltaTracker) {
        float worldPartialTicks = deltaTracker.getGameTimeDeltaPartialTick(false);
        float cameraEntityPartialTicks = mainCamera.getCameraEntityPartialTicks(deltaTracker);
        extractCamera(deltaTracker, worldPartialTicks, cameraEntityPartialTicks);
    }

    @Override
    public void ip_extractLightmap(float partialTick) {
        lightmapRenderStateExtractor.extract(
            ((GameRenderer) (Object) this).getGameRenderState().lightmapRenderState,
            partialTick
        );
    }

    @Override
    public void ip_forceExtractLightmap(float partialTick) {
        lightmapRenderStateExtractor.tick();
        lightmapRenderStateExtractor.extract(
            ((GameRenderer) (Object) this).getGameRenderState().lightmapRenderState,
            partialTick
        );
    }

    @Override
    public void ip_onClientPlayerTeleported(DeltaTracker deltaTracker) {
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        // Lightweight camera and lightmap setup — these are fast and needed
        // for correct hand rendering on the teleportation frame.
        mainCamera.setLevel(minecraft.level);
        mainCamera.setEntity(minecraft.player);
        mainCamera.update(deltaTracker);
        mainCamera.tick();
        ip_extractCamera(deltaTracker);

        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        ip_forceExtractLightmap(partialTick);
        lightmap.render(((GameRenderer) (Object) this).getGameRenderState().lightmapRenderState);

        // Sync the new renderer's last-known render state into gameRenderState.
        // Without this, gameRenderState.levelRenderState still holds OLD dimension
        // data (chunks, entities) from the extract() phase that ran before teleportation.
        // The new renderer's state has data from its last use (portal rendering),
        // which is stale but at least from the CORRECT dimension.
        var gameLRS = ((GameRenderer) (Object) this).getGameRenderState().levelRenderState;
        var newLRS = ((qouteall.imm_ptl.core.ducks.IEWorldRenderer) minecraft.levelRenderer).ip_getLevelRenderState();
        newLRS.cameraRenderState = gameLRS.cameraRenderState;
        gameLRS.chunkSectionsToRender = newLRS.chunkSectionsToRender;
        gameLRS.entityRenderStates.clear();
        gameLRS.entityRenderStates.addAll(newLRS.entityRenderStates);
        gameLRS.blockEntityRenderStates.clear();
        gameLRS.blockEntityRenderStates.addAll(newLRS.blockEntityRenderStates);
        gameLRS.haveGlowingEntities = newLRS.haveGlowingEntities;
        gameLRS.blockOutlineRenderState = newLRS.blockOutlineRenderState;
        gameLRS.blockBreakingRenderStates.clear();
        gameLRS.blockBreakingRenderStates.addAll(newLRS.blockBreakingRenderStates);
        gameLRS.gameTime = newLRS.gameTime;
        gameLRS.cloudColor = newLRS.cloudColor;
        gameLRS.cloudHeight = newLRS.cloudHeight;

        // DO NOT call levelRenderer.update() or extractLevel() here.
        // These are heavy synchronous operations (terrain culling + entity
        // extraction) that cause a noticeable frame hitch during teleportation.
        // In 1.21, the next frame's normal update/extract/render cycle handled
        // this seamlessly. The onAfterExtractLevel mixin syncs the render state
        // data each frame, so the first post-teleport frame will have correct
        // data from the vanilla pipeline without forcing it synchronously.

        minecraft.getEntityRenderDispatcher().prepare(mainCamera, minecraft.crosshairPickEntity);
        minecraft.getBlockEntityRenderDispatcher().prepare(mainCamera.position());

        itemInHandRenderer.tick();
    }

    @Shadow @Final private net.minecraft.client.renderer.fog.FogRenderer fogRenderer;
    @Shadow @Final private net.minecraft.client.renderer.ProjectionMatrixBuffer levelProjectionMatrixBuffer;
    @Shadow @Final private com.mojang.blaze3d.resource.CrossFrameResourcePool resourcePool;

    @Override
    public net.minecraft.client.renderer.fog.FogRenderer ip_getFogRenderer() { return fogRenderer; }
    @Override
    public net.minecraft.client.renderer.ProjectionMatrixBuffer ip_getLevelProjectionMatrixBuffer() { return levelProjectionMatrixBuffer; }
    @Override
    public com.mojang.blaze3d.resource.CrossFrameResourcePool ip_getResourcePool() { return resourcePool; }
}
