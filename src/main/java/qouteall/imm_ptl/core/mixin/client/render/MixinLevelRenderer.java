package qouteall.imm_ptl.core.mixin.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.OptionsRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.Validate;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.ClientWorldLoader;
import qouteall.imm_ptl.core.IPCGlobal;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.compat.iris_compatibility.IrisInterface;
import qouteall.imm_ptl.core.compat.sodium_compatibility.SodiumInterface;
import qouteall.imm_ptl.core.ducks.IEWorldRenderer;
import qouteall.imm_ptl.core.miscellaneous.IPVanillaCopy;
import qouteall.imm_ptl.core.render.CrossPortalEntityRenderer;
import qouteall.imm_ptl.core.render.FrontClipping;
import qouteall.imm_ptl.core.render.ImmPtlViewArea;
import qouteall.imm_ptl.core.render.MyGameRenderer;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.VisibleSectionDiscovery;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.RenderStates;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;
import qouteall.q_misc_util.Helper;

@SuppressWarnings("JavadocReference")
@Mixin(value = LevelRenderer.class)
public abstract class MixinLevelRenderer implements IEWorldRenderer {
    
    @Shadow
    private ClientLevel level;
    
    @Shadow
    @Final
    private EntityRenderDispatcher entityRenderDispatcher;
    
    @Shadow
    @Final
    private Minecraft minecraft;
    
    @Shadow
    private ViewArea viewArea;

    // renderEntity method removed in MC 26.1 (replaced by submitEntities)
    // transparencyChain field removed (now getTransparencyChain() method)
    // translucentTarget field removed (now this.targets.translucent ResourceHandle)
    // cullingFrustum field removed

    @Mutable
    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Shadow
    private int lastViewDistance;
    
    // private VertexBuffer starBuffer; // REMOVED in MC 26.1
    // private VertexBuffer skyBuffer; // REMOVED in MC 26.1
    // private VertexBuffer darkBuffer; // REMOVED in MC 26.1
    // private VertexBuffer cloudBuffer; // REMOVED in MC 26.1

    @Shadow
    private @Nullable SectionRenderDispatcher sectionRenderDispatcher;

    @Shadow
    @Final
    private net.minecraft.client.renderer.SectionOcclusionGraph sectionOcclusionGraph;

    @Shadow
    @Final
    private OptionsRenderState optionsRenderState;

    @Shadow
    @Final
    LevelRenderState levelRenderState;

    @Shadow
    @Final
    private FeatureRenderDispatcher featureRenderDispatcher;

    @Shadow
    @Final
    @Mutable
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;
    
    // === MC 26.1: renderLevel has been completely restructured with a frame graph pattern ===
    // The following injections targeted internal calls that no longer exist:
    // - DimensionSpecialEffects.constantAmbientLight() - removed
    // - Sheets.translucentCullBlockSheet() - removed
    // - MultiBufferSource$BufferSource.endLastBatch() - now endBatch() in addMainPass lambda
    // - LevelRenderer.renderSectionLayer() - removed (now ChunkSectionsToRender.renderGroup)
    // These need to be reimplemented using the new frame graph hooks or NeoForge events.
    // For now they are disabled to prevent runtime crashes.

    @Inject(
        method = "renderLevel",
        at = @At("RETURN")
    )
    private void onAfterTranslucentRendering(CallbackInfo ci) {
        IPCGlobal.renderer.onAfterTranslucentRendering(new Matrix4f());
    }
    
    // Force graph invalidation when visible sections is too low — this happens when
    // the initial BFS ran before chunk data arrived, so empty sections weren't known.
    // Re-running the BFS after chunks arrive allows proper propagation.
    private static int debugFrameCounter = 0;
    private int ip_lowVisibleSectionsCounter = 0;
    @Inject(method = "cullTerrain", at = @At("RETURN"))
    private void onCullTerrainEnd_Debug(Camera camera, Frustum frustum, boolean spectator, CallbackInfo ci) {
        debugFrameCounter++;

        // If visible sections is suspiciously low, force graph rebuild
        // Expected: viewDist=16 -> ~1000+ sections. Having <50 means BFS is stuck.
        int expectedMinSections = Math.max(50, viewArea.getViewDistance() * 4);
        if (visibleSections.size() < expectedMinSections) {
            ip_lowVisibleSectionsCounter++;
            // After 20 frames of low sections, force invalidation (give time for chunks to arrive)
            if (ip_lowVisibleSectionsCounter == 20 || ip_lowVisibleSectionsCounter == 60
                || ip_lowVisibleSectionsCounter == 120 || ip_lowVisibleSectionsCounter % 300 == 0) {
                sectionOcclusionGraph.invalidate();
                org.slf4j.LoggerFactory.getLogger("ImmPtlLevelRenderer").info(
                    "[ImmPtl RenderDebug] Forced graph invalidation: visibleSections={} (expected>{})",
                    visibleSections.size(), expectedMinSections
                );
            }
        } else {
            ip_lowVisibleSectionsCounter = 0;
        }

        if (debugFrameCounter % 60 == 0) {
            org.slf4j.LoggerFactory.getLogger("ImmPtlLevelRenderer").info(
                "[ImmPtl RenderDebug] visibleSections={} viewArea={} viewDist={} cameraSectionPos={}",
                visibleSections.size(),
                viewArea.getClass().getSimpleName(),
                viewArea.getViewDistance(),
                viewArea.getCameraSectionPos()
            );
            if (viewArea instanceof ImmPtlViewArea) {
                ImmPtlViewArea.logDebugStats();
            }
        }
    }

    @Inject(
        method = "cullTerrain",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onSetupTerrainBegin(
        Camera camera, Frustum frustum, boolean spectator,
        CallbackInfo ci
    ) {
        if (WorldRenderInfo.isRendering()) {
            if (level.dimension() != RenderStates.originalPlayerDimension) {
                sectionRenderDispatcher.setCameraPosition(camera.position());
            }
        }
        
        if (ip_allowOverrideTerrainSetup()) {
            if (WorldRenderInfo.isRendering()) {
                net.minecraft.util.profiling.Profiler.get().push("ip_terrain_setup");
                VisibleSectionDiscovery.discoverVisibleSections(
                    level, ((ImmPtlViewArea) viewArea),
                    camera,
                    new Frustum(frustum).offsetToFullyIncludeCameraCube(8),
                    visibleSections
                );
                net.minecraft.util.profiling.Profiler.get().pop();
                
                ci.cancel();
            }
        }
    }
    
    private boolean ip_allowOverrideTerrainSetup() {
        return !SodiumInterface.invoker.isSodiumPresent()
            && !IrisInterface.invoker.isRenderingShadowMap();
    }
    
    @Inject(
        method = "cullTerrain",
        at = @At("RETURN"),
        cancellable = true
    )
    private void onSetupTerrainEnd(
        Camera camera, Frustum frustum, boolean spectator,
        CallbackInfo ci
    ) {
        if (!WorldRenderInfo.isRendering()) {
            if (ip_allowOverrideTerrainSetup()) {
                // MC 26.1: Always use custom terrain setup when using ImmPtlViewArea.
                // The vanilla SectionOcclusionGraph BFS can't propagate through UNCOMPILED sections
                // (facesCanSeeEachother returns false), but ImmPtlViewArea creates sections on-demand
                // in columns that may not be compiled yet. Our custom VisibleSectionDiscovery
                // doesn't have this limitation.
                if (viewArea instanceof ImmPtlViewArea || MyGameRenderer.vanillaTerrainSetupOverride > 0) {
                    if (MyGameRenderer.vanillaTerrainSetupOverride > 0) {
                        MyGameRenderer.vanillaTerrainSetupOverride--;
                    }
                    
                    net.minecraft.util.profiling.Profiler.get().push("ip_terrain_setup");
                    VisibleSectionDiscovery.discoverVisibleSections(
                        level, ((ImmPtlViewArea) viewArea),
                        camera,
                        new Frustum(frustum).offsetToFullyIncludeCameraCube(8),
                        visibleSections
                    );
                    net.minecraft.util.profiling.Profiler.get().pop();
                }
                else if (IPGlobal.alwaysOverrideTerrainSetup) {
                    // debug
                    net.minecraft.util.profiling.Profiler.get().push("ip_terrain_setup_debug");
                    VisibleSectionDiscovery.discoverVisibleSections(
                        level, ((ImmPtlViewArea) viewArea),
                        camera,
                        new Frustum(frustum).offsetToFullyIncludeCameraCube(8),
                        visibleSections
                    );
                    net.minecraft.util.profiling.Profiler.get().pop();
                }
            }
        }
    }
    
    // RenderSystem.clear no longer called in renderLevel in MC 26.1 (frame graph handles clearing)
    
    @Redirect(
        method = "allChanged",
        at = @At(
            value = "NEW",
            target = "(Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;Lnet/minecraft/world/level/Level;ILnet/minecraft/client/renderer/LevelRenderer;)Lnet/minecraft/client/renderer/ViewArea;"
        )
    )
    private ViewArea redirectConstructingBuildChunkStorage(
        SectionRenderDispatcher chunkBuilder_1,
        Level world_1,
        int int_1,
        LevelRenderer worldRenderer_1
    ) {
        if (IPCGlobal.useHackedChunkRenderDispatcher) {
            return new ImmPtlViewArea(
                chunkBuilder_1, world_1, int_1, worldRenderer_1
            );
        }
        else {
            return new ViewArea(
                chunkBuilder_1, world_1, int_1, worldRenderer_1
            );
        }
    }
    
    // MC 26.1: renderEntity, renderSnowAndRain, shouldEntityAppearGlowing
    // are no longer called within renderLevel (frame graph pattern).
    // Entity rendering is now in submitEntities/addMainPass.
    // Weather is now in addWeatherPass.
    // These redirects need reimplementation with the new architecture.
    
    // sometimes we change renderDistance but we don't want to reload it
    @Inject(method = "allChanged", at = @At("HEAD"), cancellable = true)
    private void onReloadStarted(CallbackInfo ci) {
        if (WorldRenderInfo.isRendering()) {
            Helper.log("world renderer reloading cancelled during portal rendering");
            ci.cancel();
        }
    }
    
    //reload other world renderers when the main world renderer is reloaded
    @Inject(method = "allChanged", at = @At("TAIL"))
    private void onReloadFinished(CallbackInfo ci) {
        LevelRenderer this_ = (LevelRenderer) (Object) this;
        
        if (ClientWorldLoader.getIsCreatingClientWorld()) {
            return;
        }
        
        Validate.isTrue(Minecraft.getInstance().levelRenderer == this_);
        
        ClientWorldLoader._onWorldRendererReloaded();
    }
    
    // MC 26.1: renderSky method removed (sky rendering is now addSkyPass)
    // translucentTarget field removed (now ResourceHandle in LevelTargetBundle)
    // isSectionCompiled renamed to isSectionCompiledAndVisible
    // setupRender renamed to cullTerrain (handled above)
    // pollLightUpdates no longer called in renderLevel

    // if not in spectator mode, when the camera is in block chunk culling will cull chunks wrongly
    @ModifyVariable(
        method = "cullTerrain",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0 // spectator is the only boolean param in cullTerrain(Camera, Frustum, boolean)
    )
    private boolean modifyIsSpectator(boolean value) {
        if (WorldRenderInfo.isRendering()) {
            return true;
        }
        return value;
    }

    // Debug logging for section becoming non-empty
    private static int debugNonEmptyCount = 0;
    private static int debugNonEmptyFoundSection = 0;
    private static int debugNonEmptyNullSection = 0;
    @Inject(method = "onSectionBecomingNonEmpty", at = @At("HEAD"))
    private void onSectionBecomingNonEmpty_Debug(long sectionNode, CallbackInfo ci) {
        debugNonEmptyCount++;
        boolean foundSection = false;
        if (viewArea instanceof ImmPtlViewArea immPtlVA) {
            int sx = net.minecraft.core.SectionPos.x(sectionNode);
            int sy = net.minecraft.core.SectionPos.y(sectionNode);
            int sz = net.minecraft.core.SectionPos.z(sectionNode);
            foundSection = immPtlVA.rawGet(sx, sy, sz) != null;
        }
        if (foundSection) {
            debugNonEmptyFoundSection++;
        } else {
            debugNonEmptyNullSection++;
        }
        if (debugNonEmptyCount <= 10 || debugNonEmptyCount % 50 == 0) {
            org.slf4j.LoggerFactory.getLogger("ImmPtlLevelRenderer").info(
                "[ImmPtl RenderDebug] onSectionBecomingNonEmpty sectionNode={} pos=[{},{},{}] foundSection={} totalCalls={} found={} null={}",
                sectionNode,
                net.minecraft.core.SectionPos.x(sectionNode),
                net.minecraft.core.SectionPos.y(sectionNode),
                net.minecraft.core.SectionPos.z(sectionNode),
                foundSection,
                debugNonEmptyCount, debugNonEmptyFoundSection, debugNonEmptyNullSection
            );
        }
    }

    /**
     * when rendering portal, it won't call {@link ViewArea#repositionCamera(double, double)}
     * So {@link ViewArea#getRenderSectionAt} will return incorrect result
     */
    @Inject(
        method = "isSectionCompiledAndVisible",
        at = @At("HEAD"),
        cancellable = true
    )
    private void onIsChunkCompiled(BlockPos blockPos, CallbackInfoReturnable<Boolean> cir) {
        if (PortalRendering.isRendering()) {
            if (!SodiumInterface.invoker.isSodiumPresent()) {
                if (viewArea instanceof ImmPtlViewArea immPtlViewArea) {
                    cir.setReturnValue(ip_isChunkCompiled(immPtlViewArea, blockPos));
                }
            }
        }
    }

    private boolean ip_isChunkCompiled(ImmPtlViewArea immPtlViewArea, BlockPos blockPos) {
        SectionPos sectionPos = SectionPos.of(blockPos);
        var renderChunk = immPtlViewArea.rawGet(
            sectionPos.x(), sectionPos.y(), sectionPos.z()
        );

        return renderChunk != null
            && renderChunk.getSectionMesh() != net.minecraft.client.renderer.chunk.CompiledSectionMesh.UNCOMPILED;
    }
    
    @Override
    public EntityRenderDispatcher ip_getEntityRenderDispatcher() {
        return entityRenderDispatcher;
    }
    
    @Override
    public ViewArea ip_getBuiltChunkStorage() {
        return viewArea;
    }
    
    @Override
    public void ip_myRenderEntity(
        Entity entity,
        double cameraX,
        double cameraY,
        double cameraZ,
        float partialTick,
        PoseStack matrixStack,
        MultiBufferSource vertexConsumerProvider
    ) {
        // renderEntity method removed in MC 26.1
        // Entity rendering is now handled through submitEntities in the frame graph
    }

    @Override
    public PostChain portal_getTransparencyShader() {
        // transparencyChain field removed in MC 26.1 (now getTransparencyChain() method)
        return null;
    }

    @Override
    public void portal_setTransparencyShader(PostChain arg) {
        // transparencyChain field removed in MC 26.1
    }
    
    @Override
    public RenderBuffers ip_getRenderBuffers() {
        return renderBuffers;
    }
    
    @Override
    public void ip_setRenderBuffers(RenderBuffers arg) {
        renderBuffers = arg;
    }
    
    @Override
    public Frustum portal_getFrustum() {
        // cullingFrustum field removed in MC 26.1
        return null;
    }

    @Override
    public void portal_setFrustum(Frustum arg) {
        // cullingFrustum field removed in MC 26.1
    }
    
    @Override
    public void portal_fullyDispose() {
        // VertexBuffer fields (starBuffer, skyBuffer, darkBuffer, cloudBuffer)
        // and deinitTransparency() were removed in MC 26.1

        featureRenderDispatcher.close();
        level = null;
    }
    
    @Override
    public void portal_setChunkInfoList(ObjectArrayList<SectionRenderDispatcher.RenderSection> arg) {
        visibleSections = arg;
    }
    
    @Override
    public ObjectArrayList<SectionRenderDispatcher.RenderSection> portal_getChunkInfoList() {
        return visibleSections;
    }

    @Override
    public LevelRenderState ip_getLevelRenderState() {
        return levelRenderState;
    }

    @Override
    public OptionsRenderState ip_getOptionsRenderState() {
        return optionsRenderState;
    }
}
