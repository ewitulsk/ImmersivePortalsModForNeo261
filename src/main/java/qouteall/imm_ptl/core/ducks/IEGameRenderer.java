package qouteall.imm_ptl.core.ducks;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.Lightmap;

public interface IEGameRenderer {
    void ip_setLightmapTextureManager(Lightmap manager);

    Lightmap ip_getLightmapTextureManager();

    boolean ip_getDoRenderHand();

    void ip_setDoRenderHand(boolean doRenderHand);

    void ip_setCamera(Camera camera);

    void ip_setIsRenderingPanorama(boolean cond);

    // MC 26.1: Re-extract camera render state from the current mainCamera.
    // Needed when switching worlds for portal rendering.
    void ip_extractCamera(net.minecraft.client.DeltaTracker deltaTracker);

    // MC 26.1: Accessors for direct LevelRenderer.renderLevel() calls
    net.minecraft.client.renderer.fog.FogRenderer ip_getFogRenderer();
    net.minecraft.client.renderer.ProjectionMatrixBuffer ip_getLevelProjectionMatrixBuffer();
    com.mojang.blaze3d.resource.CrossFrameResourcePool ip_getResourcePool();
}
