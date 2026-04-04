package qouteall.imm_ptl.core.render;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import de.nick1st.imm_ptl.events.ClientCleanupEvent;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import qouteall.imm_ptl.core.ducks.IECamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.IPCGlobal;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.block_manipulation.BlockManipulationClient;
import qouteall.imm_ptl.core.compat.iris_compatibility.IrisInterface;
import qouteall.imm_ptl.core.compat.sodium_compatibility.SodiumInterface;
import qouteall.imm_ptl.core.ducks.IEGameRenderer;
import qouteall.imm_ptl.core.ducks.IEMinecraftClient;
import qouteall.imm_ptl.core.ducks.IEParticleManager;
import qouteall.imm_ptl.core.ducks.IEWorldRenderer;
import qouteall.imm_ptl.core.miscellaneous.IPVanillaCopy;
import qouteall.imm_ptl.core.mixin.client.render.IESectionRenderDispatcher;
import qouteall.imm_ptl.core.render.context_management.DimensionRenderHelper;
import qouteall.imm_ptl.core.render.context_management.FogRendererContext;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.RenderStates;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;
import qouteall.q_misc_util.my_util.LimitedLogger;
import qouteall.q_misc_util.my_util.Plane;

import java.util.Stack;
import java.util.function.Consumer;

//@OnlyIn(Dist.CLIENT)
public class MyGameRenderer {
    // Lazy-initialized: Minecraft instance may not exist during mod loading in MC 26.1
    public static Minecraft client() { return Minecraft.getInstance(); }
    
    private static final LimitedLogger limitedLogger = new LimitedLogger(10);

    private static void copyFogData(
        net.minecraft.client.renderer.fog.FogData from,
        net.minecraft.client.renderer.fog.FogData to
    ) {
        to.environmentalStart = from.environmentalStart;
        to.renderDistanceStart = from.renderDistanceStart;
        to.environmentalEnd = from.environmentalEnd;
        to.renderDistanceEnd = from.renderDistanceEnd;
        to.skyEnd = from.skyEnd;
        to.cloudEnd = from.cloudEnd;
        to.color.set(from.color);
    }

    private static void copyOptionsRenderState(
        net.minecraft.client.renderer.state.OptionsRenderState from,
        net.minecraft.client.renderer.state.OptionsRenderState to
    ) {
        to.cloudRange = from.cloudRange;
        to.cutoutLeaves = from.cutoutLeaves;
        to.improvedTransparency = from.improvedTransparency;
        to.ambientOcclusion = from.ambientOcclusion;
        to.menuBackgroundBlurriness = from.menuBackgroundBlurriness;
        to.panoramaSpeed = from.panoramaSpeed;
        to.maxAnisotropyValue = from.maxAnisotropyValue;
        to.textureFiltering = from.textureFiltering;
        to.bobView = from.bobView;
        to.hideGui = from.hideGui;
        to.screenEffectScale = from.screenEffectScale;
        to.glintSpeed = from.glintSpeed;
        to.glintStrength = from.glintStrength;
        to.damageTiltStrength = from.damageTiltStrength;
        to.backgroundForChatOnly = from.backgroundForChatOnly;
        to.textBackgroundOpacity = from.textBackgroundOpacity;
        to.cloudStatus = from.cloudStatus;
        to.cameraType = from.cameraType;
        to.renderDistance = from.renderDistance;
    }
    
//    public static final int MAX_SECONDARY_BUFFER_NUM = 2;
    
    // portal rendering and outer world rendering uses different buffer builder storages
    private static Stack<RenderBuffers> secondaryRenderBuffers = new Stack<>();
    private static int usingRenderBuffersObjectNum = 0;
    
    // the vanilla visibility sections discovery code is multithreaded
    // when the player teleports through a portal, on the first frame it will not work normally
    // so use IP's non-multi-threaded algorithm at the first frame
    public static int vanillaTerrainSetupOverride = 0;
    
    public static boolean enablePortalCaveCulling = true;
    
    public static void init() {
        NeoForge.EVENT_BUS.addListener(ClientCleanupEvent.class, e -> secondaryRenderBuffers.clear());
    }
    
    @Nullable
    private static RenderBuffers acquireRenderBuffersObject() {
//        if (usingRenderBuffersObjectNum >= MAX_SECONDARY_BUFFER_NUM) {
//            return null;
//        }
        usingRenderBuffersObjectNum++;
        
        if (secondaryRenderBuffers.isEmpty()) {
            return new RenderBuffers(0);
        }
        else {
            return secondaryRenderBuffers.pop();
        }
    }
    
    private static void returnRenderBuffersObject(RenderBuffers renderBuffers) {
        usingRenderBuffersObjectNum--;
        secondaryRenderBuffers.push(renderBuffers);
    }
    
    public static void renderWorldNew(
        WorldRenderInfo worldRenderInfo,
        Consumer<Runnable> invokeWrapper
    ) {
        WorldRenderInfo.pushRenderInfo(worldRenderInfo);
        
        switchAndRenderTheWorld(
            worldRenderInfo.world,
            worldRenderInfo.cameraPos,
            worldRenderInfo.cameraPos,
            invokeWrapper,
            worldRenderInfo.renderDistance,
            worldRenderInfo.doRenderHand
        );
        
        WorldRenderInfo.popRenderInfo();
    }
    
    private static void switchAndRenderTheWorld(
        ClientLevel newWorld,
        Vec3 thisTickCameraPos,
        Vec3 lastTickCameraPos,
        Consumer<Runnable> invokeWrapper,
        int renderDistance,
        boolean doRenderHand
    ) {
        if (!enablePortalCaveCulling) {
            client().smartCull = false;
        }
        
        if (!PortalRendering.shouldEnableSodiumCaveCulling()) {
            client().smartCull = false;
        }
        
        ResourceKey<Level> newDimension = newWorld.dimension();
        
        LevelRenderer worldRenderer = ClientWorldLoader.getWorldRenderer(newDimension);
        IEWorldRenderer ieWorldRenderer = (IEWorldRenderer) worldRenderer;
        var portalLevelRenderState = ieWorldRenderer.ip_getLevelRenderState();
        
        CHelper.checkGlError();
        
        IEGameRenderer ieGameRenderer = (IEGameRenderer) client().gameRenderer;
        DimensionRenderHelper helper =
            ClientWorldLoader.getDimensionRenderHelper(newDimension);
        Camera newCamera = new Camera();
        // MC 26.1: Camera.level must be set for getCameraEntityPartialTicks()
        newCamera.setLevel(newWorld);

        // store old state
        ClientLevel oldWorld = client().level;
        LevelRenderer oldWorldRenderer = client().levelRenderer;
        Lightmap oldLightmap = ieGameRenderer.ip_getLightmapTextureManager();
        boolean oldNoClip = client().player.noPhysics;
        boolean oldDoRenderHand = ieGameRenderer.ip_getDoRenderHand();
        ObjectArrayList<SectionRenderDispatcher.RenderSection> oldChunkInfoList =
            ((IEWorldRenderer) oldWorldRenderer).portal_getChunkInfoList();
        HitResult oldCrosshairTarget = client().hitResult;
        Camera oldCamera = client().gameRenderer.getMainCamera();
        Camera oldCameraSnapshot = new Camera();
        ((IECamera) oldCameraSnapshot).ip_copyStateFrom(oldCamera);
        Camera oldOriginalCamera = RenderStates.originalCamera;
        PostChain oldTransparencyShader = ((IEWorldRenderer) worldRenderer).portal_getTransparencyShader();
        RenderBuffers oldRenderBuffers = ((IEWorldRenderer) worldRenderer).ip_getRenderBuffers();
        RenderBuffers oldClientRenderBuffers = client().renderBuffers();
        SectionBufferBuilderPack oldSectionRenderDispatcherFixedBuffers =
            ((IESectionRenderDispatcher) worldRenderer.getSectionRenderDispatcher())
                .ip_getFixedBuffers();
        Frustum oldFrustum = ((IEWorldRenderer) worldRenderer).portal_getFrustum();
        var oldShaderFog = RenderSystem.getShaderFog();
        
        // the projection matrix contains view bobbing.
        // the view bobbing is related with scale
        // In MC 26.1, projection matrix is managed by GPU buffers, not RenderSystem
        Matrix4f oldModelViewMatrix = new Matrix4f(RenderSystem.getModelViewMatrix());
        RenderSystem.backupProjectionMatrix();
        
        ObjectArrayList<SectionRenderDispatcher.RenderSection> newChunkInfoList =
            VisibleSectionDiscovery.takeList();
        ((IEWorldRenderer) oldWorldRenderer).portal_setChunkInfoList(newChunkInfoList);
        
        Object irisPipeline = IrisInterface.invoker.getPipeline(worldRenderer);

        copyOptionsRenderState(
            client().gameRenderer.getGameRenderState().optionsRenderState,
            ieWorldRenderer.ip_getOptionsRenderState()
        );
        
        // switch (note: it will no longer switch the world that client player is in )
        ((IEMinecraftClient) client()).ip_setWorldRenderer(worldRenderer);
        client().level = newWorld;
        ieGameRenderer.ip_setLightmapTextureManager(helper.lightmapTexture);
        
        // In MC 26.1, BlockEntityRenderDispatcher no longer has a settable 'level' field
        client().player.noPhysics = true;
        ieGameRenderer.ip_setDoRenderHand(doRenderHand);
        
        FogRendererContext.swappingManager.pushSwapping(newDimension);
        ((IEParticleManager) client().particleEngine).ip_setWorld(newWorld);
        if (BlockManipulationClient.remotePointedDim == newDimension) {
            client().hitResult = BlockManipulationClient.remoteHitResult;
        }
        if (!PortalRendering.shouldRenderHitResult()) {
            client().hitResult = null;
        }
        RenderStates.originalCamera = oldCameraSnapshot;
        
        RenderBuffers newRenderBuffers = null;
        if (IPGlobal.useSecondaryEntityVertexConsumer) {
            newRenderBuffers = acquireRenderBuffersObject();
            if (newRenderBuffers != null) {
                ((IEWorldRenderer) worldRenderer).ip_setRenderBuffers(newRenderBuffers);
                ((IEMinecraftClient) client()).ip_setRenderBuffers(newRenderBuffers);
                
                /*
                  the vanilla buffer pack may be used by {@link net.minecraft.client.renderer.MultiBufferSource.BufferSource}
                  The BufferSource does not always immediately finish building.
                  Reusing that may cause "Already Building" error in Buffer Builder when doing main-thread chunk rebuilding.
                  This does not occur in vanilla because vanilla does main-thread chunk rebuilding before entity rendering. With portal rendering it could do chunk rebuilding after some entity rendering.
                 */
                ((IESectionRenderDispatcher) worldRenderer.getSectionRenderDispatcher())
                    .ip_setFixedBuffers(newRenderBuffers.fixedBufferPack());
            }
            else{
                // draw the content in the buffers,
                // to avoid messing with content in the portals
                // TODO it may draw with wrong stencil func here
                client().renderBuffers().bufferSource().endBatch();
            }
        }
        
        Object newSodiumContext = SodiumInterface.invoker.createNewContext(renderDistance);
        SodiumInterface.invoker.switchContextWithCurrentWorldRenderer(newSodiumContext);
        
        ((IEWorldRenderer) worldRenderer).portal_setTransparencyShader(null);
        
        RenderSystem.getModelViewMatrix().identity();

        IrisInterface.invoker.setPipeline(worldRenderer, null);
        
        // MC 26.1: Set up the portal camera render state.
        // Strategy: save the outer camera's good projection, let newCamera compute
        // position/rotation, then extract into cameraState and restore projection.
        {
            var cameraState = portalLevelRenderState.cameraRenderState;
            var outerCameraState = client().gameRenderer.getGameRenderState().levelRenderState.cameraRenderState;

            // Save the outer world's valid projection matrix
            org.joml.Matrix4f savedProjection = new org.joml.Matrix4f(outerCameraState.projectionMatrix);
            float savedDepthFar = outerCameraState.depthFar;

            // Set up new camera with entity, level, and let it compute rotation/position
            newCamera.setEntity(client().player);
            newCamera.setLevel(newWorld);
            newCamera.update(client().getDeltaTracker());

            // Override position to portal destination
            IECamera ieCamera = (IECamera) newCamera;
            ieCamera.portal_setPos(thisTickCameraPos);

            // Tick the camera to update the attribute probe (fog color, sky color, etc.)
            // for the destination world/position. Without this, fog is black.
            newCamera.tick();

            // Mirror the fully initialized portal camera into GameRenderer.mainCamera for the
            // duration of the inner render. 26.1 still has subsystems such as the lightmap
            // extractor reading renderer.getMainCamera() directly.
            ((IECamera) oldCamera).ip_copyStateFrom(newCamera);

            // Refresh the destination lightmap after the portal camera is fully initialized.
            // In 26.1 the extractor reads mainCamera/client.level state directly, so doing this
            // earlier leaves the helper lightmap stuck on stale or black values.
            ieGameRenderer.ip_forceExtractLightmap(RenderStates.getPartialTick());
            helper.lightmapTexture.render(
                client().gameRenderer.getGameRenderState().lightmapRenderState
            );

            // Extract the new camera's render state (position, rotation, etc.) into cameraState
            float cameraEntityPartialTicks = newCamera.getCameraEntityPartialTicks(client().getDeltaTracker());
            newCamera.extractRenderState(cameraState, cameraEntityPartialTicks);

            // Override position again (extractRenderState set it from the camera)
            cameraState.pos = thisTickCameraPos;

            // Restore the saved valid projection (newCamera's projection was broken/Inf)
            cameraState.projectionMatrix.set(savedProjection);
            cameraState.depthFar = savedDepthFar;

            // Apply portal camera transformation to the view rotation matrix.
            // This rotates the view to account for portal orientation differences.
            // Use TransformationManager which reads the WorldRenderInfo stack.
            Matrix4f transformedViewRotation = TransformationManager.processTransformation(
                newCamera, new Matrix4f(cameraState.viewRotationMatrix)
            );
            cameraState.viewRotationMatrix.set(transformedViewRotation);

            // Compute fog for the new world/position
            // Compute fog for the destination world
            cameraState.fogType = newCamera.getFluidInCamera();
            copyFogData(
                ((IEGameRenderer) client().gameRenderer).ip_getFogRenderer().setupFog(
                    newCamera,
                    client().options.getEffectiveRenderDistance(),
                    client().getDeltaTracker(),
                    0.0f,
                    newWorld
                ),
                cameraState.fogData
            );

            // Rebuild cull frustum at portal destination with the transformed view rotation
            org.joml.Matrix4f viewRotMatrix = new org.joml.Matrix4f(cameraState.viewRotationMatrix);
            newCamera.prepareCullFrustum(viewRotMatrix, new org.joml.Matrix4f(savedProjection), thisTickCameraPos);
        }

        // Cull terrain for the portal world (populates visibleSections via sectionOcclusionGraph)
        worldRenderer.update(newCamera);

        // Extract visible sections, entities, sky, etc. for the portal world's LevelRenderer.
        DeltaTracker dt = client().getDeltaTracker();
        float deltaPartialTick = dt.getGameTimeDeltaPartialTick(false);
        worldRenderer.extractLevel(dt, newCamera, deltaPartialTick);

        // Re-prepare chunk renders with the portal-transformed view rotation matrix.
        // extractLevel used the raw camera rotation, but we need the portal-transformed one.
        var cameraState2 = portalLevelRenderState.cameraRenderState;
        portalLevelRenderState.chunkSectionsToRender =
            worldRenderer.prepareChunkRenders(cameraState2.viewRotationMatrix);

        // MC 26.1: Update Globals UBO with the portal camera position.
        // The terrain shader uses CameraBlockPos/CameraOffset from this UBO to offset chunks.
        // Without this, chunks are positioned relative to the outer world's camera.
        client().gameRenderer.getGlobalSettingsUniform().update(
            client().getWindow().getWidth(),
            client().getWindow().getHeight(),
            client().options.glintStrength().get(),
            newWorld.getGameTime(),
            client().getDeltaTracker(),
            0, // menuBlurRadius
            thisTickCameraPos,
            false // useRgss
        );

        // Enable front clipping to hide geometry behind the portal surface.
        // The clipping plane is at the portal's destination surface, facing the camera.
        // Shaders have gl_ClipDistance[0] injected by MixinGlDevice_ShaderTransform,
        // and the uniform is set by MixinGlCommandEncoder_ClipUniform.
        if (PortalRendering.isRendering()) {
            var clippingPlane = PortalRendering.getActiveClippingPlane();
            if (clippingPlane != null) {
                FrontClipping.setupInnerClipping(clippingPlane, new Matrix4f(), 0);
            }
        }

        //invoke rendering — call LevelRenderer.renderLevel() directly
        invokeWrapper.accept(() -> {
            net.minecraft.util.profiling.Profiler.get().push("render_portal_content");
            IEGameRenderer ieGR = (IEGameRenderer) client().gameRenderer;
            var cameraState = portalLevelRenderState.cameraRenderState;
            org.joml.Matrix4f modelViewMat = new org.joml.Matrix4f(cameraState.viewRotationMatrix);

            com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(
                ieGR.ip_getLevelProjectionMatrixBuffer().getBuffer(
                    new org.joml.Matrix4f(cameraState.projectionMatrix)
                ),
                com.mojang.blaze3d.ProjectionType.PERSPECTIVE
            );

            ieGR.ip_getFogRenderer().updateBuffer(cameraState.fogData);
            var terrainFog = ieGR.ip_getFogRenderer().getBuffer(
                net.minecraft.client.renderer.fog.FogRenderer.FogMode.WORLD
            );

            // Re-render the destination lightmap immediately before terrain rendering.
            // The lightmap was extracted earlier with correct dimension values, but
            // rendering it here ensures the GPU texture is up-to-date when terrain
            // shaders sample it via Sampler2.
            var lmRenderState = client().gameRenderer.getGameRenderState().lightmapRenderState;
            lmRenderState.needsUpdate = true;
            ((IEGameRenderer) client().gameRenderer).ip_getLightmapTextureManager().render(lmRenderState);

            var chunkSections = portalLevelRenderState.chunkSectionsToRender;

            worldRenderer.renderLevel(
                ieGR.ip_getResourcePool(),
                client().getDeltaTracker(),
                false,
                cameraState,
                modelViewMat,
                terrainFog,
                cameraState.fogData.color,
                true,
                chunkSections
            );

            net.minecraft.util.profiling.Profiler.get().pop();
        });

        // Disable front clipping after portal content rendering
        FrontClipping.disableClipping();
        
        SodiumInterface.invoker.switchContextWithCurrentWorldRenderer(newSodiumContext);
        
        //recover
        
        ((IEMinecraftClient) client()).ip_setWorldRenderer(oldWorldRenderer);
        client().level = oldWorld;
        ieGameRenderer.ip_setLightmapTextureManager(oldLightmap);
        // In MC 26.1, BlockEntityRenderDispatcher no longer has a settable 'level' field
        client().player.noPhysics = oldNoClip;
        ieGameRenderer.ip_setDoRenderHand(oldDoRenderHand);
        
        ((IEParticleManager) client().particleEngine).ip_setWorld(oldWorld);
        client().hitResult = oldCrosshairTarget;
        ((IECamera) oldCamera).ip_copyStateFrom(oldCameraSnapshot);
        RenderStates.originalCamera = oldOriginalCamera;
        
        ((IEWorldRenderer) worldRenderer).portal_setTransparencyShader(oldTransparencyShader);
        
        FogRendererContext.swappingManager.popSwapping();
        
        ((IEWorldRenderer) oldWorldRenderer).portal_setChunkInfoList(oldChunkInfoList);
        VisibleSectionDiscovery.returnList(newChunkInfoList);
        
        ((IEWorldRenderer) worldRenderer).ip_setRenderBuffers(oldRenderBuffers);
        ((IEMinecraftClient) client()).ip_setRenderBuffers(oldClientRenderBuffers);
        ((IESectionRenderDispatcher) worldRenderer.getSectionRenderDispatcher())
            .ip_setFixedBuffers(oldSectionRenderDispatcherFixedBuffers);
        if (newRenderBuffers != null) {
            returnRenderBuffersObject(newRenderBuffers);
        }

        RenderSystem.restoreProjectionMatrix();

        // The portal pass runs immediately before the outer hand render. Rebuild
        // the outer camera render state explicitly so the hand path does not keep
        // a portal-world transform/fog state for the rest of the frame.
        ieGameRenderer.ip_extractCamera(client().getDeltaTracker());

        // The model-view stack is used by renderItemInHand via push/pop. If the
        // inner world render leaves the stack at the wrong depth, the hand gets
        // rendered in world-space positions. Clear the stack and restore the
        // outer top matrix explicitly.
        RenderSystem.getModelViewStack().clear();
        RenderSystem.getModelViewMatrix().set(oldModelViewMatrix);

        // Restore the system-level fog reference for subsequent draws (hand, composite).
        // Do NOT call updateBuffer() here — the fog ring buffer still holds the portal
        // world's fog data that the GPU is reading for the portal terrain draw calls.
        // Overwriting it would race with the GPU and cause missing fog in the portal view.
        // Nothing after this point needs the terrain fog buffer (hand uses FogMode.NONE,
        // composite doesn't use fog uniforms). The next frame's extract() writes fresh fog.
        if (oldShaderFog != null) {
            RenderSystem.setShaderFog(oldShaderFog);
        }
        // Restore Globals UBO with outer world camera position
        client().gameRenderer.getGlobalSettingsUniform().update(
            client().getWindow().getWidth(),
            client().getWindow().getHeight(),
            client().options.glintStrength().get(),
            oldWorld.getGameTime(),
            client().getDeltaTracker(),
            0,
            oldCamera.position(),
            false
        );

        ((IEWorldRenderer) worldRenderer).portal_setFrustum(oldFrustum);

        IrisInterface.invoker.setPipeline(worldRenderer, irisPipeline);
        
        client().getEntityRenderDispatcher()
            .prepare(
                oldCamera,
                client().crosshairPickEntity
            );
        client().getBlockEntityRenderDispatcher().prepare(oldCamera.position());
        
        CHelper.checkGlError();
        
        client().smartCull = true;
    }
    
    /**
     * {@link LevelRenderer#renderLevel}
     */
    @IPVanillaCopy
    public static void resetFogState() {
        // In MC 26.1, FogRenderer is an instance class, not static.
        // Fog setup is now done via FogRenderer.setupFog() instance method
        // called during the render loop. This is a no-op placeholder.
    }

    public static void updateFogColor() {
        // In MC 26.1, FogRenderer.setupColor() no longer exists as a static method.
        // Fog color is computed via the instance method computeFogColor().
    }
    
    /**
     * {@link LevelRenderer#renderLevel}
     */
    @IPVanillaCopy
    public static void resetDiffuseLighting() {
        // In MC 26.1, Lighting is no longer static. It's an instance class
        // with updateLevel(CardinalLighting.Type) method.
        // The level lighting setup is handled by the render loop automatically.
    }

    /**
     * Applies oblique near-plane clipping to the projection matrix.
     * Modifies the near plane to coincide with the portal surface on the
     * destination side, clipping all geometry behind it. Based on Eric
     * Lengyel's technique.
     *
     * IMPORTANT: This must be applied AFTER frustum culling (which needs the
     * original projection) and ONLY to the projection used for rendering.
     * Applying it before culling makes the frustum degenerate.
     */
    private static void applyObliqueNearPlane(
        org.joml.Matrix4f projection,
        org.joml.Matrix4f viewRotation,
        Plane clippingPlane,
        Vec3 cameraPos
    ) {
        Vec3 planeNormal = clippingPlane.normal();
        Vec3 planePoint = clippingPlane.pos().subtract(cameraPos);

        // Transform clip plane to view space
        org.joml.Vector4f clipNormalView = new org.joml.Vector4f(
            (float) planeNormal.x, (float) planeNormal.y, (float) planeNormal.z, 0
        );
        org.joml.Matrix4f viewRotInvT = new org.joml.Matrix4f(viewRotation)
            .invert().transpose();
        viewRotInvT.transform(clipNormalView);

        org.joml.Vector4f planePointView = new org.joml.Vector4f(
            (float) planePoint.x, (float) planePoint.y, (float) planePoint.z, 1
        );
        viewRotation.transform(planePointView);
        float d = -(clipNormalView.x * planePointView.x +
                     clipNormalView.y * planePointView.y +
                     clipNormalView.z * planePointView.z);

        org.joml.Vector4f clipPlane = new org.joml.Vector4f(
            clipNormalView.x, clipNormalView.y, clipNormalView.z, d
        );

        // Lengyel's oblique projection: q = P^{-1} * (sign(C.x), sign(C.y), 1, 1)
        org.joml.Matrix4f invProj = new org.joml.Matrix4f(projection).invert();
        org.joml.Vector4f q = new org.joml.Vector4f(
            Math.signum(clipPlane.x),
            Math.signum(clipPlane.y),
            1.0f,
            1.0f
        );
        invProj.transform(q);

        float scale = 2.0f / clipPlane.dot(q);
        if (Float.isInfinite(scale) || Float.isNaN(scale)) {
            return; // Degenerate case, skip
        }

        // Replace the third row of the projection matrix
        projection.m02(clipPlane.x * scale);
        projection.m12(clipPlane.y * scale);
        projection.m22(clipPlane.z * scale + 1.0f);
        projection.m32(clipPlane.w * scale);
    }

}
