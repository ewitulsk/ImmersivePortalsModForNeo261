package qouteall.imm_ptl.core.mixin.common.position_sync;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.ducks.IEPlayerPositionLookS2CPacket;

// In MC 26.1, ClientboundPlayerPositionPacket is a record using StreamCodec.composite().
// We wrap the STREAM_CODEC to piggyback dimension data, matching the old write()/read() approach.
// Since the STREAM_CODEC is only replaced when the mod is loaded, both encode and decode
// are unconditional — if this codec is active, both sides have the mod.
@Mixin(ClientboundPlayerPositionPacket.class)
public class MixinPlayerPositionLookS2CPacket implements IEPlayerPositionLookS2CPacket {
    @Shadow @Final @Mutable
    public static StreamCodec<FriendlyByteBuf, ClientboundPlayerPositionPacket> STREAM_CODEC;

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

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void onStaticInit(CallbackInfo ci) {
        StreamCodec<FriendlyByteBuf, ClientboundPlayerPositionPacket> original = STREAM_CODEC;
        STREAM_CODEC = new StreamCodec<FriendlyByteBuf, ClientboundPlayerPositionPacket>() {
            @Override
            public ClientboundPlayerPositionPacket decode(FriendlyByteBuf buf) {
                ClientboundPlayerPositionPacket packet = original.decode(buf);
                // Always read dimension — if this wrapped codec is active, both sides have the mod
                ResourceKey<Level> dim = buf.readResourceKey(Registries.DIMENSION);
                ((IEPlayerPositionLookS2CPacket) (Object) packet).ip_setPlayerDimension(dim);
                return packet;
            }

            @Override
            public void encode(FriendlyByteBuf buf, ClientboundPlayerPositionPacket packet) {
                original.encode(buf, packet);
                // Always write dimension — server always sets it via ip_setPlayerDimension()
                ResourceKey<Level> dim = ((IEPlayerPositionLookS2CPacket) (Object) packet).ip_getPlayerDimension();
                if (dim != null) {
                    buf.writeResourceKey(dim);
                } else {
                    // Fallback: write overworld if dimension not explicitly set
                    buf.writeResourceKey(Level.OVERWORLD);
                }
            }
        };
    }
}
