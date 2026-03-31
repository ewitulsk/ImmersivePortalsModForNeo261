package qouteall.imm_ptl.core.mixin.client.sync;

import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import org.spongepowered.asm.mixin.Mixin;

// In MC 26.1, ClientboundPlayerPositionPacket is a record with StreamCodec.
// The old FriendlyByteBuf constructor no longer exists.
// Dimension piggybacking on this packet needs to be reimplemented using
// a custom StreamCodec or separate packet.
@Mixin(ClientboundPlayerPositionPacket.class)
public class MixinClientboundPlayerPositionPacket {
}
