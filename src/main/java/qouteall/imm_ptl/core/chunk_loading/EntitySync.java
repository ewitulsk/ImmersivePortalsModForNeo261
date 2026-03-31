package qouteall.imm_ptl.core.chunk_loading;

import de.nick1st.imm_ptl.events.DimensionEvents;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import qouteall.imm_ptl.core.ducks.IEChunkMap;
import qouteall.imm_ptl.core.ducks.IETrackedEntity;
import qouteall.imm_ptl.core.network.PacketRedirection;

public class EntitySync {
    
    public static void init() {
        NeoForge.EVENT_BUS.addListener(DimensionEvents.BeforeRemovingDimensionEvent.class,
                beforeRemovingDimensionEvent -> EntitySync.forceRemoveDimension(beforeRemovingDimensionEvent.dimension));
    }
    
    /**
     * regarding the players in all dimensions
     */
    private static int debugUpdateCount = 0;

    public static void update(MinecraftServer server) {
        net.minecraft.util.profiling.Profiler.get().push("ip_entity_tracking_update");
        debugUpdateCount++;

        for (ServerLevel world : server.getAllLevels()) {
            PacketRedirection.withForceRedirect(
                world,
                () -> {
                    ChunkMap chunkMap = world.getChunkSource().chunkMap;
                    Int2ObjectMap<ChunkMap.TrackedEntity> entityTrackerMap =
                        ((IEChunkMap) chunkMap).ip_getEntityTrackerMap();
                    DistanceManager distanceManager = chunkMap.getDistanceManager();

                    int portalCount = 0;
                    for (ChunkMap.TrackedEntity trackedEntity : entityTrackerMap.values()) {
                        IETrackedEntity ieTrackedEntity = (IETrackedEntity) trackedEntity;
                        if (ieTrackedEntity.ip_getEntity() instanceof qouteall.imm_ptl.core.portal.Portal) {
                            portalCount++;
                        }
                        ieTrackedEntity.ip_updateEntityTrackingStatus();
                    }
                    if (debugUpdateCount % 13 == 1 && portalCount > 0) {
                        org.slf4j.LoggerFactory.getLogger("ImmPtlEntitySync").info(
                            "[ImmPtl EntityDebug] update dim={} trackedEntities={} portals={}",
                            world.dimension().identifier(), entityTrackerMap.size(), portalCount
                        );
                    }
                }
            );
        }
        
        net.minecraft.util.profiling.Profiler.get().pop();
    }
    
    public static void tick(MinecraftServer server) {
        net.minecraft.util.profiling.Profiler.get().push("ip_entity_tracking_tick");
        
        for (ServerLevel world : server.getAllLevels()) {
            PacketRedirection.withForceRedirect(
                world,
                () -> {
                    ChunkMap chunkMap = world.getChunkSource().chunkMap;
                    Int2ObjectMap<ChunkMap.TrackedEntity> entityTrackerMap =
                        ((IEChunkMap) chunkMap).ip_getEntityTrackerMap();
                    DistanceManager distanceManager = chunkMap.getDistanceManager();
                    
                    for (ChunkMap.TrackedEntity trackedEntity : entityTrackerMap.values()) {
                        IETrackedEntity ieTrackedEntity = (IETrackedEntity) trackedEntity;
                        
                        long chunkPos = ieTrackedEntity.ip_getEntity().chunkPosition().pack();
                        if (distanceManager.inEntityTickingRange(chunkPos)) {
                            ieTrackedEntity.ip_sendChanges();
                        }
                    }
                }
            );
            
            
        }
        
        net.minecraft.util.profiling.Profiler.get().pop();
    }
    
    private static void forceRemoveDimension(ServerLevel world) {
    
    }
    
}
