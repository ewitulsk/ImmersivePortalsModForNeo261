package qouteall.imm_ptl.core.mixin.client;

import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.render.context_management.RenderStates;

import java.util.List;

// MC 26.1: getSystemInformation() removed from DebugScreenOverlay
// Debug info is now collected via DebugScreenDisplayer pattern
// TODO: Reimplement debug text display for MC 26.1
@Mixin(DebugScreenOverlay.class)
public class MixinDebugScreenOverlay {
}
