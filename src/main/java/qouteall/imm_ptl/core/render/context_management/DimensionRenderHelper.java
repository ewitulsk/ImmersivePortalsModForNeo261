package qouteall.imm_ptl.core.render.context_management;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.world.level.Level;
import qouteall.imm_ptl.core.ducks.IEGameRenderer;
import qouteall.q_misc_util.Helper;

public class DimensionRenderHelper {
    private static Minecraft client() { return Minecraft.getInstance(); }
    public final Level world;

    public final Lightmap lightmapTexture;

    public DimensionRenderHelper(Level world) {
        this.world = world;

        if (client().level == world) {
            IEGameRenderer gameRenderer = (IEGameRenderer) client().gameRenderer;

            lightmapTexture = ((IEGameRenderer) client().gameRenderer).ip_getLightmapTextureManager();
        }
        else {
            // In MC 26.1, Lightmap constructor takes no arguments
            lightmapTexture = new Lightmap();
            Helper.log("Created lightmap texture for " + world.dimension().identifier());
        }
    }

    public void tick() {
        // In MC 26.1, Lightmap.tick() is replaced by Lightmap.render(LightmapRenderState)
        // This is now handled by the main render loop
    }

    public void cleanUp() {
        if (lightmapTexture != ((IEGameRenderer) client().gameRenderer).ip_getLightmapTextureManager()) {
            lightmapTexture.close();
        }
    }

}
