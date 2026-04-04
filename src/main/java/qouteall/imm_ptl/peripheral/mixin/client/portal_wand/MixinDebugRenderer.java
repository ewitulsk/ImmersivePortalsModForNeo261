package qouteall.imm_ptl.peripheral.mixin.client.portal_wand;

import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;

// In MC 26.1, DebugRenderer.render() was replaced by DebugRenderer.emitGizmos().
// Portal wand rendering is now done via RenderLevelStageEvent in PortalWandItem.initClient().
@Mixin(DebugRenderer.class)
public class MixinDebugRenderer {
}
