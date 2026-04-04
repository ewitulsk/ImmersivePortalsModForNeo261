package qouteall.imm_ptl.core.chunk_loading;

import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.apache.commons.lang3.Validate;
import qouteall.imm_ptl.core.McHelper;
import qouteall.imm_ptl.core.network.PacketRedirection;

import java.util.Map;
import java.util.Set;

public class WorldInfoSender {
    public static void init() {
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> {
            net.minecraft.util.profiling.Profiler.get().push("portal_send_world_info");
            if (McHelper.getServerGameTime() % 100 == 42) {
                for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                    Set<ResourceKey<Level>> visibleDimensions = ImmPtlChunkTracking.getVisibleDimensions(player);

                    // sync overworld status when the player is not in overworld
                    if (player.level().dimension() != Level.OVERWORLD) {
                        ServerLevel overworld = event.getServer().getLevel(Level.OVERWORLD);
                        Validate.notNull(overworld, "missing overworld");
                        sendWorldInfo(player, overworld);
                    }

                    event.getServer().getAllLevels().forEach(thisWorld -> {
                        if (isNonOverworldSurfaceDimension(thisWorld)) {
                            if (visibleDimensions.contains(thisWorld.dimension())) {
                                sendWorldInfo(player, thisWorld);
                            }
                        }
                    });

                }
            }
            net.minecraft.util.profiling.Profiler.get().pop();

        });
    }

    //send the daytime and weather info to player when player is in nether
    public static void sendWorldInfo(ServerPlayer player, ServerLevel world) {
        ResourceKey<Level> remoteDimension = world.dimension();

        // Sync time using the new WorldClock system in MC 26.1.
        // The ClientboundSetTimePacket now carries gameTime + clock state updates.
        // We send a full clock sync packet so the client has correct time for this world.
        ServerClockManager clockManager = world.getServer().clockManager();
        ClientboundSetTimePacket timePacket = clockManager.createFullSyncPacket();
        PacketRedirection.sendRedirectedMessage(
            player,
            world.dimension(),
            timePacket
        );

        if (world.isRaining()) {
            PacketRedirection.sendRedirectedMessage(
                    player,
                    world.dimension(),
                    new ClientboundGameEventPacket(
                            ClientboundGameEventPacket.START_RAINING,
                            0.0F
                    )
            );
        } else {
            //if the weather is already not raining when the player logs in then no need to sync
            //if the weather turned to not raining then elsewhere syncs it
        }

        PacketRedirection.sendRedirectedMessage(
                player,
                world.dimension(),
                new ClientboundGameEventPacket(
                        ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                        world.getRainLevel(1.0F)
                )
        );
        PacketRedirection.sendRedirectedMessage(
                player,
                world.dimension(),
                new ClientboundGameEventPacket(
                        ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE,
                        world.getThunderLevel(1.0F)
                )
        );
    }

    public static boolean isNonOverworldSurfaceDimension(Level world) {
        return world.dimensionType().hasSkyLight() && world.dimension() != Level.OVERWORLD;
    }
}
