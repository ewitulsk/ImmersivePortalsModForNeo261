package qouteall.imm_ptl.core.compat.sodium_compatibility;

// Disabled: Sodium doesn't have a 26.1 version yet
// import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;

public class SodiumRenderingContext {
    // Disabled: Sodium doesn't have a 26.1 version yet
    // public SortedRenderLists renderLists;

    public int renderDistance;

    public SodiumRenderingContext(int renderDistance) {
        this.renderDistance = renderDistance;
        // Disabled: Sodium doesn't have a 26.1 version yet
        // this.renderLists = SortedRenderLists.empty();
    }
}
