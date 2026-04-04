package qouteall.imm_ptl.core.compat.sodium_compatibility;

// Disabled: Sodium doesn't have a 26.1 version yet
// import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
// import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
// import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkStatus;
// import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkTrackerHolder;
// import net.caffeinemc.mods.sodium.client.render.texture.SpriteUtil;
// import net.caffeinemc.mods.sodium.client.world.LevelRendererExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jetbrains.annotations.Nullable;
// import qouteall.imm_ptl.core.compat.mixin.sodium.IESodiumWorldRenderer;
import qouteall.imm_ptl.core.render.FrustumCuller;

//@OnlyIn(Dist.CLIENT)
public class SodiumInterface {

    @Nullable
    public static FrustumCuller frustumCuller = null;

    public static class Invoker {
        public boolean isSodiumPresent() {
            return false;
        }

        public Object createNewContext(int renderDistance) {
            return null;
        }

        public void switchContextWithCurrentWorldRenderer(Object context) {

        }

        public void markSpriteActive(TextureAtlasSprite sprite) {

        }

        public void onClientChunkLoaded(ClientLevel world, int chunkX, int chunkZ) {

        }

        public void onClientChunkUnloaded(ClientLevel world, int chunkX, int chunkZ) {

        }
    }

    public static Invoker invoker = new Invoker();

    // Disabled: Sodium doesn't have a 26.1 version yet
    // public static class OnSodiumPresent extends Invoker { ... }

}
