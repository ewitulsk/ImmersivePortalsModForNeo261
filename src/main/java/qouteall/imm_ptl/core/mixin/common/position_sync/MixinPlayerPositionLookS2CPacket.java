package qouteall.imm_ptl.core.mixin.common.position_sync;

import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import qouteall.imm_ptl.core.ducks.IEPlayerPositionLookS2CPacket;

// In MC 26.1, ClientboundPlayerPositionPacket is a record and uses StreamCodec.
// The dimension field is stored as a transient mixin field and accessed via the duck interface.
// Serialization of the extra dimension data is handled by ImmPtlNetworking's custom packets.
@Mixin(ClientboundPlayerPositionPacket.class)
public class MixinPlayerPositionLookS2CPacket implements IEPlayerPositionLookS2CPacket {
    @Unique
    private ResourceKey<Level> playerDimension;

    @Override
    public ResourceKey<Level> ip_getPlayerDimension() {
        return playerDimension;
    }

    @Override
    public void ip_setPlayerDimension(ResourceKey<Level> dimension) {
        playerDimension = dimension;
    }
}
