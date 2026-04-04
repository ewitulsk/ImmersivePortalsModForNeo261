package qouteall.imm_ptl.core.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import qouteall.imm_ptl.core.ducks.IEAbstractClientPlayer;

@Mixin(AbstractClientPlayer.class)
public abstract class MixinAbstractClientPlayer extends Entity implements IEAbstractClientPlayer {
    // Dummy constructor for extending Entity in mixin
    private MixinAbstractClientPlayer() {
        super(null, null);
    }

    @Override
    public void ip_setClientLevel(ClientLevel clientWorld) {
        // In MC 26.1, the level field is on Entity. Use setLevel to update it.
        this.setLevel(clientWorld);
    }
}
