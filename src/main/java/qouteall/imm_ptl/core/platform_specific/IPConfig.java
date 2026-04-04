package qouteall.imm_ptl.core.platform_specific;

import com.google.gson.JsonObject;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;
import qouteall.imm_ptl.core.IPGlobal;
import qouteall.imm_ptl.core.portal.nether_portal.BlockPortalShape;
import qouteall.imm_ptl.peripheral.platform_specific.IPFeatureControl;
import qouteall.q_misc_util.Helper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class IPConfig {

    // ======================== CLIENT CONFIG ========================

    public static final ModConfigSpec CLIENT_SPEC;

    // Client visible configs
    static final ModConfigSpec.IntValue MAX_PORTAL_LAYER;
    static final ModConfigSpec.BooleanValue LAG_ATTACK_PROOF;
    static final ModConfigSpec.BooleanValue ENABLE_CROSS_PORTAL_SOUND;
    static final ModConfigSpec.BooleanValue PURE_MIRROR;
    static final ModConfigSpec.BooleanValue RENDER_YOURSELF_IN_PORTAL;
    static final ModConfigSpec.BooleanValue CORRECT_CROSS_PORTAL_ENTITY_RENDERING;
    static final ModConfigSpec.BooleanValue REDUCED_PORTAL_RENDERING;
    static final ModConfigSpec.BooleanValue NETHER_PORTAL_OVERLAY;
    static final ModConfigSpec.BooleanValue ENABLE_NETHER_PORTAL_EFFECT;
    static final ModConfigSpec.BooleanValue ENABLE_CLIENT_PERFORMANCE_ADJUSTMENT;
    static final ModConfigSpec.BooleanValue CLIENT_TOLERANT_VERSION_MISMATCH_WITH_SERVER;
    static final ModConfigSpec.BooleanValue COMPATIBILITY_RENDER_MODE;

    // Client invisible configs
    static final ModConfigSpec.BooleanValue CHECK_MOD_INFO_FROM_INTERNET;
    static final ModConfigSpec.BooleanValue ENABLE_UPDATE_NOTIFICATION;
    static final ModConfigSpec.BooleanValue SHARED_BLOCK_MESH_BUFFER_OPTIMIZATION;
    static final ModConfigSpec.BooleanValue ENABLE_CLIPPING_MECHANISM;
    static final ModConfigSpec.BooleanValue VISIBILITY_PREDICTION;
    static final ModConfigSpec.BooleanValue USE_DEPTH_CLAMP_FOR_PORTAL_RENDERING;
    static final ModConfigSpec.BooleanValue ENABLE_CROSS_PORTAL_VIEW;
    static final ModConfigSpec.IntValue PORTAL_RENDER_LIMIT;
    static final ModConfigSpec.BooleanValue DO_CHECK_GL_ERROR;
    static final ModConfigSpec.BooleanValue SHADERPACK_WARNING;
    static final ModConfigSpec.IntValue PORTAL_WAND_CURSOR_ALIGNMENT;
    static final ModConfigSpec.BooleanValue SAVE_MEMORY_IN_BUFFER_PACK;
    static final ModConfigSpec.BooleanValue INITIAL_SCREEN_SHOWN;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("client_visible");

        MAX_PORTAL_LAYER = builder
            .comment("The maximum portal-in-portal rendering layer. 0 means not rendering portal content.")
            .defineInRange("maxPortalLayer", 5, 0, 10);
        LAG_ATTACK_PROOF = builder
            .comment("When enabled, the client will reduce portal rendering when FPS is low.")
            .define("lagAttackProof", true);
        ENABLE_CROSS_PORTAL_SOUND = builder
            .define("enableCrossPortalSound", true);
        PURE_MIRROR = builder
            .comment("If true, portal rendering will not render the player.")
            .define("pureMirror", false);
        RENDER_YOURSELF_IN_PORTAL = builder
            .define("renderYourselfInPortal", true);
        CORRECT_CROSS_PORTAL_ENTITY_RENDERING = builder
            .comment("If true, entities will be correctly rendered across portals.")
            .define("correctCrossPortalEntityRendering", true);
        REDUCED_PORTAL_RENDERING = builder
            .define("reducedPortalRendering", false);
        NETHER_PORTAL_OVERLAY = builder
            .define("netherPortalOverlay", false);
        ENABLE_NETHER_PORTAL_EFFECT = builder
            .define("enableNetherPortalEffect", true);
        ENABLE_CLIENT_PERFORMANCE_ADJUSTMENT = builder
            .comment("Automatically reduce portal rendering when the client performance is low.")
            .define("enableClientPerformanceAdjustment", true);
        CLIENT_TOLERANT_VERSION_MISMATCH_WITH_SERVER = builder
            .define("clientTolerantVersionMismatchWithServer", false);
        COMPATIBILITY_RENDER_MODE = builder
            .comment("Use compatibility rendering mode. May fix some rendering issues but may also cause others.")
            .define("compatibilityRenderMode", false);

        builder.pop();

        builder.push("client_internal");

        CHECK_MOD_INFO_FROM_INTERNET = builder
            .define("checkModInfoFromInternet", true);
        ENABLE_UPDATE_NOTIFICATION = builder
            .define("enableUpdateNotification", true);
        SHARED_BLOCK_MESH_BUFFER_OPTIMIZATION = builder
            .define("sharedBlockMeshBufferOptimization", true);
        ENABLE_CLIPPING_MECHANISM = builder
            .define("enableClippingMechanism", true);
        VISIBILITY_PREDICTION = builder
            .define("visibilityPrediction", true);
        USE_DEPTH_CLAMP_FOR_PORTAL_RENDERING = builder
            .define("useDepthClampForPortalRendering", true);
        ENABLE_CROSS_PORTAL_VIEW = builder
            .define("enableCrossPortalView", true);
        PORTAL_RENDER_LIMIT = builder
            .defineInRange("portalRenderLimit", 200, 0, 1000);
        DO_CHECK_GL_ERROR = builder
            .define("doCheckGlError", false);
        SHADERPACK_WARNING = builder
            .define("shaderpackWarning", true);
        PORTAL_WAND_CURSOR_ALIGNMENT = builder
            .comment("0 for no alignment")
            .defineInRange("portalWandCursorAlignment", 2, 0, 64);
        SAVE_MEMORY_IN_BUFFER_PACK = builder
            .define("saveMemoryInBufferPack", false);
        INITIAL_SCREEN_SHOWN = builder
            .define("initialScreenShown", false);

        builder.pop();

        CLIENT_SPEC = builder.build();
    }

    // ======================== COMMON CONFIG ========================

    public static final ModConfigSpec COMMON_SPEC;

    // Common visible configs
    static final ModConfigSpec.EnumValue<IPGlobal.NetherPortalMode> NETHER_PORTAL_MODE;
    static final ModConfigSpec.EnumValue<IPGlobal.EndPortalMode> END_PORTAL_MODE;
    static final ModConfigSpec.BooleanValue ENABLE_MIRROR_CREATION;
    static final ModConfigSpec.BooleanValue ENABLE_WARNING;
    static final ModConfigSpec.BooleanValue LIGHT_VANILLA_NETHER_PORTAL_WHEN_CROUCHING;
    static final ModConfigSpec.BooleanValue ENABLE_SERVER_PERFORMANCE_ADJUSTMENT;
    static final ModConfigSpec.BooleanValue ENABLE_DATAPACK_PORTAL_GEN;
    static final ModConfigSpec.IntValue INDIRECT_LOADING_RADIUS_CAP;
    static final ModConfigSpec.IntValue REGULAR_PORTAL_LENGTH_LIMIT;
    static final ModConfigSpec.IntValue SCALE_LIMIT;
    static final ModConfigSpec.BooleanValue EASE_CREATIVE_PERMISSION;
    static final ModConfigSpec.BooleanValue EASE_COMMAND_STICK_PERMISSION;
    static final ModConfigSpec.BooleanValue PORTALS_CHANGE_GRAVITY_BY_DEFAULT;
    static final ModConfigSpec.BooleanValue PORTAL_WAND_USABLE_ON_SURVIVAL_MODE;

    // Common invisible configs
    static final ModConfigSpec.IntValue PORTAL_SEARCHING_RANGE;
    static final ModConfigSpec.BooleanValue SERVER_SIDE_NORMAL_CHUNK_LOADING;
    static final ModConfigSpec.BooleanValue TELEPORTATION_DEBUG;
    static final ModConfigSpec.BooleanValue LOOSE_MOVEMENT_CHECK;
    static final ModConfigSpec.BooleanValue CHUNK_PACKET_DEBUG;
    static final ModConfigSpec.BooleanValue ENABLE_IMM_PTL_CHUNK_LOADING;
    static final ModConfigSpec.BooleanValue SERVER_TOLERANT_VERSION_MISMATCH_WITH_CLIENT;
    static final ModConfigSpec.BooleanValue SERVER_REJECT_CLIENT_WITHOUT_IMM_PTL;
    static final ModConfigSpec.BooleanValue SERVER_TELEPORT_LOGGING;
    static final ModConfigSpec.BooleanValue ENABLE_CROSS_PORTAL_INTERACTION;
    static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_WARNINGS;
    static final ModConfigSpec.ConfigValue<String> DIM_STACK_PRESET;

    static {
        boolean vanillaDefault = IPFeatureControl.enableVanillaBehaviorChangingByDefault();

        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("common_visible");

        NETHER_PORTAL_MODE = builder
            .defineEnum("netherPortalMode",
                vanillaDefault ? IPGlobal.NetherPortalMode.adaptive : IPGlobal.NetherPortalMode.vanilla);
        END_PORTAL_MODE = builder
            .defineEnum("endPortalMode",
                vanillaDefault ? IPGlobal.EndPortalMode.normal : IPGlobal.EndPortalMode.vanilla);
        ENABLE_MIRROR_CREATION = builder
            .define("enableMirrorCreation", vanillaDefault);
        ENABLE_WARNING = builder
            .define("enableWarning", true);
        LIGHT_VANILLA_NETHER_PORTAL_WHEN_CROUCHING = builder
            .define("lightVanillaNetherPortalWhenCrouching", true);
        ENABLE_SERVER_PERFORMANCE_ADJUSTMENT = builder
            .comment("Automatically reduce chunk loading when server performance is low.")
            .define("enableServerPerformanceAdjustment", true);
        ENABLE_DATAPACK_PORTAL_GEN = builder
            .define("enableDatapackPortalGen", true);
        INDIRECT_LOADING_RADIUS_CAP = builder
            .comment("The cap of the indirect chunk loading radius.")
            .defineInRange("indirectLoadingRadiusCap", 8, 1, 32);
        REGULAR_PORTAL_LENGTH_LIMIT = builder
            .defineInRange("regularPortalLengthLimit", 64, 3, 64);
        SCALE_LIMIT = builder
            .defineInRange("scaleLimit", 30, 4, 128);
        EASE_CREATIVE_PERMISSION = builder
            .comment("Allow non-op players in creative mode to use portal commands.")
            .define("easeCreativePermission", true);
        EASE_COMMAND_STICK_PERMISSION = builder
            .comment("Allow non-op players to use portal command sticks.")
            .define("easeCommandStickPermission", false);
        PORTALS_CHANGE_GRAVITY_BY_DEFAULT = builder
            .define("portalsChangeGravityByDefault", false);
        PORTAL_WAND_USABLE_ON_SURVIVAL_MODE = builder
            .define("portalWandUsableOnSurvivalMode", false);

        builder.pop();

        builder.push("common_internal");

        PORTAL_SEARCHING_RANGE = builder
            .defineInRange("portalSearchingRange", 128, 32, 1000);
        SERVER_SIDE_NORMAL_CHUNK_LOADING = builder
            .define("serverSideNormalChunkLoading", true);
        TELEPORTATION_DEBUG = builder
            .define("teleportationDebug", false);
        LOOSE_MOVEMENT_CHECK = builder
            .define("looseMovementCheck", false);
        CHUNK_PACKET_DEBUG = builder
            .define("chunkPacketDebug", false);
        ENABLE_IMM_PTL_CHUNK_LOADING = builder
            .define("enableImmPtlChunkLoading", true);
        SERVER_TOLERANT_VERSION_MISMATCH_WITH_CLIENT = builder
            .define("serverTolerantVersionMismatchWithClient", false);
        SERVER_REJECT_CLIENT_WITHOUT_IMM_PTL = builder
            .define("serverRejectClientWithoutImmPtl", true);
        SERVER_TELEPORT_LOGGING = builder
            .define("serverTeleportLogging", false);
        ENABLE_CROSS_PORTAL_INTERACTION = builder
            .define("enableCrossPortalInteraction", true);
        DISABLED_WARNINGS = builder
            .defineListAllowEmpty("disabledWarnings", ArrayList::new, e -> e instanceof String);
        DIM_STACK_PRESET = builder
            .comment("JSON string for dimension stack preset. Empty means no preset.")
            .define("dimStackPreset", "");

        builder.pop();

        COMMON_SPEC = builder.build();
    }

    // ======================== SINGLETON FACADE ========================

    private static final IPConfig INSTANCE = new IPConfig();

    // Client visible fields
    public int maxPortalLayer = 5;
    public boolean lagAttackProof = true;
    public boolean enableCrossPortalSound = true;
    public boolean pureMirror = false;
    public boolean renderYourselfInPortal = true;
    public boolean correctCrossPortalEntityRendering = true;
    public boolean reducedPortalRendering = false;
    public boolean netherPortalOverlay = false;
    public boolean enableNetherPortalEffect = true;
    public boolean enableClientPerformanceAdjustment = true;
    public boolean clientTolerantVersionMismatchWithServer = false;
    public boolean compatibilityRenderMode = false;

    // Client invisible fields
    public boolean checkModInfoFromInternet = true;
    public boolean enableUpdateNotification = true;
    public boolean sharedBlockMeshBufferOptimization = true;
    public boolean enableClippingMechanism = true;
    public boolean visibilityPrediction = true;
    public boolean useDepthClampForPortalRendering = true;
    public boolean enableCrossPortalView = true;
    public int portalRenderLimit = 200;
    public boolean doCheckGlError = false;
    public boolean shaderpackWarning = true;
    public int portalWandCursorAlignment = 2;
    public boolean saveMemoryInBufferPack = false;
    public boolean initialScreenShown = false;

    // Common visible fields
    public IPGlobal.NetherPortalMode netherPortalMode =
        IPFeatureControl.enableVanillaBehaviorChangingByDefault() ?
            IPGlobal.NetherPortalMode.adaptive : IPGlobal.NetherPortalMode.vanilla;
    public IPGlobal.EndPortalMode endPortalMode =
        IPFeatureControl.enableVanillaBehaviorChangingByDefault() ?
            IPGlobal.EndPortalMode.normal : IPGlobal.EndPortalMode.vanilla;
    public boolean enableMirrorCreation =
        IPFeatureControl.enableVanillaBehaviorChangingByDefault();
    public boolean enableWarning = true;
    public boolean lightVanillaNetherPortalWhenCrouching = true;
    public boolean enableServerPerformanceAdjustment = true;
    public boolean enableDatapackPortalGen = true;
    public int indirectLoadingRadiusCap = 8;
    public int regularPortalLengthLimit = 64;
    public int scaleLimit = 30;
    public boolean easeCreativePermission = true;
    public boolean easeCommandStickPermission = false;
    public boolean portalsChangeGravityByDefault = false;
    public boolean portalWandUsableOnSurvivalMode = false;

    // Common invisible fields
    public int portalSearchingRange = 128;
    public boolean serverSideNormalChunkLoading = true;
    public boolean teleportationDebug = false;
    public boolean looseMovementCheck = false;
    public boolean chunkPacketDebug = false;
    public boolean enableImmPtlChunkLoading = true;
    public boolean serverTolerantVersionMismatchWithClient = false;
    public boolean serverRejectClientWithoutImmPtl = true;
    public boolean serverTeleportLogging = false;
    public boolean enableCrossPortalInteraction = true;
    public HashSet<String> disabledWarnings = new HashSet<>();

    @Nullable
    public JsonObject dimStackPreset = null;

    public static IPConfig getConfig() {
        return INSTANCE;
    }

    /**
     * Load values from NeoForge config specs into the facade fields.
     * Called on config load and reload events.
     */
    public void loadFromSpec() {
        // Client config
        if (CLIENT_SPEC.isLoaded()) {
            maxPortalLayer = MAX_PORTAL_LAYER.get();
            lagAttackProof = LAG_ATTACK_PROOF.get();
            enableCrossPortalSound = ENABLE_CROSS_PORTAL_SOUND.get();
            pureMirror = PURE_MIRROR.get();
            renderYourselfInPortal = RENDER_YOURSELF_IN_PORTAL.get();
            correctCrossPortalEntityRendering = CORRECT_CROSS_PORTAL_ENTITY_RENDERING.get();
            reducedPortalRendering = REDUCED_PORTAL_RENDERING.get();
            netherPortalOverlay = NETHER_PORTAL_OVERLAY.get();
            enableNetherPortalEffect = ENABLE_NETHER_PORTAL_EFFECT.get();
            enableClientPerformanceAdjustment = ENABLE_CLIENT_PERFORMANCE_ADJUSTMENT.get();
            clientTolerantVersionMismatchWithServer = CLIENT_TOLERANT_VERSION_MISMATCH_WITH_SERVER.get();
            compatibilityRenderMode = COMPATIBILITY_RENDER_MODE.get();

            checkModInfoFromInternet = CHECK_MOD_INFO_FROM_INTERNET.get();
            enableUpdateNotification = ENABLE_UPDATE_NOTIFICATION.get();
            sharedBlockMeshBufferOptimization = SHARED_BLOCK_MESH_BUFFER_OPTIMIZATION.get();
            enableClippingMechanism = ENABLE_CLIPPING_MECHANISM.get();
            visibilityPrediction = VISIBILITY_PREDICTION.get();
            useDepthClampForPortalRendering = USE_DEPTH_CLAMP_FOR_PORTAL_RENDERING.get();
            enableCrossPortalView = ENABLE_CROSS_PORTAL_VIEW.get();
            portalRenderLimit = PORTAL_RENDER_LIMIT.get();
            doCheckGlError = DO_CHECK_GL_ERROR.get();
            shaderpackWarning = SHADERPACK_WARNING.get();
            portalWandCursorAlignment = PORTAL_WAND_CURSOR_ALIGNMENT.get();
            saveMemoryInBufferPack = SAVE_MEMORY_IN_BUFFER_PACK.get();
            initialScreenShown = INITIAL_SCREEN_SHOWN.get();
        }

        // Common config
        if (COMMON_SPEC.isLoaded()) {
            netherPortalMode = NETHER_PORTAL_MODE.get();
            endPortalMode = END_PORTAL_MODE.get();
            enableMirrorCreation = ENABLE_MIRROR_CREATION.get();
            enableWarning = ENABLE_WARNING.get();
            lightVanillaNetherPortalWhenCrouching = LIGHT_VANILLA_NETHER_PORTAL_WHEN_CROUCHING.get();
            enableServerPerformanceAdjustment = ENABLE_SERVER_PERFORMANCE_ADJUSTMENT.get();
            enableDatapackPortalGen = ENABLE_DATAPACK_PORTAL_GEN.get();
            indirectLoadingRadiusCap = INDIRECT_LOADING_RADIUS_CAP.get();
            regularPortalLengthLimit = REGULAR_PORTAL_LENGTH_LIMIT.get();
            scaleLimit = SCALE_LIMIT.get();
            easeCreativePermission = EASE_CREATIVE_PERMISSION.get();
            easeCommandStickPermission = EASE_COMMAND_STICK_PERMISSION.get();
            portalsChangeGravityByDefault = PORTALS_CHANGE_GRAVITY_BY_DEFAULT.get();
            portalWandUsableOnSurvivalMode = PORTAL_WAND_USABLE_ON_SURVIVAL_MODE.get();

            portalSearchingRange = PORTAL_SEARCHING_RANGE.get();
            serverSideNormalChunkLoading = SERVER_SIDE_NORMAL_CHUNK_LOADING.get();
            teleportationDebug = TELEPORTATION_DEBUG.get();
            looseMovementCheck = LOOSE_MOVEMENT_CHECK.get();
            chunkPacketDebug = CHUNK_PACKET_DEBUG.get();
            enableImmPtlChunkLoading = ENABLE_IMM_PTL_CHUNK_LOADING.get();
            serverTolerantVersionMismatchWithClient = SERVER_TOLERANT_VERSION_MISMATCH_WITH_CLIENT.get();
            serverRejectClientWithoutImmPtl = SERVER_REJECT_CLIENT_WITHOUT_IMM_PTL.get();
            serverTeleportLogging = SERVER_TELEPORT_LOGGING.get();
            enableCrossPortalInteraction = ENABLE_CROSS_PORTAL_INTERACTION.get();

            List<? extends String> warnings = DISABLED_WARNINGS.get();
            disabledWarnings = new HashSet<>(warnings);

            String dimStackJson = DIM_STACK_PRESET.get();
            if (dimStackJson == null || dimStackJson.isEmpty()) {
                dimStackPreset = null;
            } else {
                try {
                    dimStackPreset = IPGlobal.gson.fromJson(dimStackJson, JsonObject.class);
                } catch (Exception e) {
                    Helper.err("Failed to parse dimStackPreset from config");
                    dimStackPreset = null;
                }
            }
        }
    }

    /**
     * Save current facade field values back to the NeoForge config specs.
     */
    public void saveConfigFile() {
        // Client config
        if (CLIENT_SPEC.isLoaded()) {
            MAX_PORTAL_LAYER.set(maxPortalLayer);
            LAG_ATTACK_PROOF.set(lagAttackProof);
            ENABLE_CROSS_PORTAL_SOUND.set(enableCrossPortalSound);
            PURE_MIRROR.set(pureMirror);
            RENDER_YOURSELF_IN_PORTAL.set(renderYourselfInPortal);
            CORRECT_CROSS_PORTAL_ENTITY_RENDERING.set(correctCrossPortalEntityRendering);
            REDUCED_PORTAL_RENDERING.set(reducedPortalRendering);
            NETHER_PORTAL_OVERLAY.set(netherPortalOverlay);
            ENABLE_NETHER_PORTAL_EFFECT.set(enableNetherPortalEffect);
            ENABLE_CLIENT_PERFORMANCE_ADJUSTMENT.set(enableClientPerformanceAdjustment);
            CLIENT_TOLERANT_VERSION_MISMATCH_WITH_SERVER.set(clientTolerantVersionMismatchWithServer);
            COMPATIBILITY_RENDER_MODE.set(compatibilityRenderMode);

            CHECK_MOD_INFO_FROM_INTERNET.set(checkModInfoFromInternet);
            ENABLE_UPDATE_NOTIFICATION.set(enableUpdateNotification);
            SHARED_BLOCK_MESH_BUFFER_OPTIMIZATION.set(sharedBlockMeshBufferOptimization);
            ENABLE_CLIPPING_MECHANISM.set(enableClippingMechanism);
            VISIBILITY_PREDICTION.set(visibilityPrediction);
            USE_DEPTH_CLAMP_FOR_PORTAL_RENDERING.set(useDepthClampForPortalRendering);
            ENABLE_CROSS_PORTAL_VIEW.set(enableCrossPortalView);
            PORTAL_RENDER_LIMIT.set(portalRenderLimit);
            DO_CHECK_GL_ERROR.set(doCheckGlError);
            SHADERPACK_WARNING.set(shaderpackWarning);
            PORTAL_WAND_CURSOR_ALIGNMENT.set(portalWandCursorAlignment);
            SAVE_MEMORY_IN_BUFFER_PACK.set(saveMemoryInBufferPack);
            INITIAL_SCREEN_SHOWN.set(initialScreenShown);
        }

        // Common config
        if (COMMON_SPEC.isLoaded()) {
            NETHER_PORTAL_MODE.set(netherPortalMode);
            END_PORTAL_MODE.set(endPortalMode);
            ENABLE_MIRROR_CREATION.set(enableMirrorCreation);
            ENABLE_WARNING.set(enableWarning);
            LIGHT_VANILLA_NETHER_PORTAL_WHEN_CROUCHING.set(lightVanillaNetherPortalWhenCrouching);
            ENABLE_SERVER_PERFORMANCE_ADJUSTMENT.set(enableServerPerformanceAdjustment);
            ENABLE_DATAPACK_PORTAL_GEN.set(enableDatapackPortalGen);
            INDIRECT_LOADING_RADIUS_CAP.set(indirectLoadingRadiusCap);
            REGULAR_PORTAL_LENGTH_LIMIT.set(regularPortalLengthLimit);
            SCALE_LIMIT.set(scaleLimit);
            EASE_CREATIVE_PERMISSION.set(easeCreativePermission);
            EASE_COMMAND_STICK_PERMISSION.set(easeCommandStickPermission);
            PORTALS_CHANGE_GRAVITY_BY_DEFAULT.set(portalsChangeGravityByDefault);
            PORTAL_WAND_USABLE_ON_SURVIVAL_MODE.set(portalWandUsableOnSurvivalMode);

            PORTAL_SEARCHING_RANGE.set(portalSearchingRange);
            SERVER_SIDE_NORMAL_CHUNK_LOADING.set(serverSideNormalChunkLoading);
            TELEPORTATION_DEBUG.set(teleportationDebug);
            LOOSE_MOVEMENT_CHECK.set(looseMovementCheck);
            CHUNK_PACKET_DEBUG.set(chunkPacketDebug);
            ENABLE_IMM_PTL_CHUNK_LOADING.set(enableImmPtlChunkLoading);
            SERVER_TOLERANT_VERSION_MISMATCH_WITH_CLIENT.set(serverTolerantVersionMismatchWithClient);
            SERVER_REJECT_CLIENT_WITHOUT_IMM_PTL.set(serverRejectClientWithoutImmPtl);
            SERVER_TELEPORT_LOGGING.set(serverTeleportLogging);
            ENABLE_CROSS_PORTAL_INTERACTION.set(enableCrossPortalInteraction);

            DISABLED_WARNINGS.set(new ArrayList<>(disabledWarnings));

            if (dimStackPreset != null) {
                DIM_STACK_PRESET.set(IPGlobal.gson.toJson(dimStackPreset));
            } else {
                DIM_STACK_PRESET.set("");
            }
        }
    }

    public void onConfigChanged() {
        indirectLoadingRadiusCap = Mth.clamp(indirectLoadingRadiusCap, 1, 32);
        regularPortalLengthLimit = Mth.clamp(regularPortalLengthLimit, 3, 64);
        scaleLimit = Mth.clamp(scaleLimit, 8, 128);
        if (netherPortalMode == null) {
            netherPortalMode = IPGlobal.NetherPortalMode.adaptive;
        }
        if (endPortalMode == null) {
            endPortalMode = IPGlobal.EndPortalMode.normal;
        }

        IPGlobal.renderMode = compatibilityRenderMode ? IPGlobal.RenderMode.compatibility : IPGlobal.RenderMode.normal;
        IPGlobal.enableWarning = enableWarning;
        IPGlobal.enableMirrorCreation = enableMirrorCreation;
        IPGlobal.doCheckGlError = doCheckGlError;
        IPGlobal.maxPortalLayer = maxPortalLayer;
        IPGlobal.lagAttackProof = lagAttackProof;
        IPGlobal.portalRenderLimit = portalRenderLimit;
        IPGlobal.netherPortalFindingRadius = portalSearchingRange;
        IPGlobal.renderYourselfInPortal = renderYourselfInPortal;
        IPGlobal.activeLoading = serverSideNormalChunkLoading;
        IPGlobal.teleportationDebugEnabled = teleportationDebug;
        IPGlobal.correctCrossPortalEntityRendering = correctCrossPortalEntityRendering;
        IPGlobal.looseMovementCheck = looseMovementCheck;
        IPGlobal.pureMirror = pureMirror;
        IPGlobal.indirectLoadingRadiusCap = indirectLoadingRadiusCap;
        IPGlobal.netherPortalMode = netherPortalMode;
        IPGlobal.endPortalMode = endPortalMode;
        IPGlobal.reducedPortalRendering = reducedPortalRendering;
        IPGlobal.offsetOcclusionQuery = visibilityPrediction;
        IPGlobal.netherPortalOverlay = netherPortalOverlay;
        IPGlobal.scaleLimit = scaleLimit;
        IPGlobal.easeCreativePermission = easeCreativePermission;
        IPGlobal.easeCommandStickPermission = easeCommandStickPermission;
        IPGlobal.enableSharedBlockMeshBuffers = sharedBlockMeshBufferOptimization;
        IPGlobal.enableDatapackPortalGen = enableDatapackPortalGen;
        IPGlobal.enableCrossPortalView = enableCrossPortalView;
        IPGlobal.enableClippingMechanism = enableClippingMechanism;
        IPGlobal.lightVanillaNetherPortalWhenCrouching = lightVanillaNetherPortalWhenCrouching;
        IPGlobal.enableNetherPortalEffect = enableNetherPortalEffect;
        IPGlobal.enableClientPerformanceAdjustment = enableClientPerformanceAdjustment;
        IPGlobal.enableServerPerformanceAdjustment = enableServerPerformanceAdjustment;
        IPGlobal.enableCrossPortalSound = enableCrossPortalSound;
        IPGlobal.checkModInfoFromInternet = checkModInfoFromInternet;
        IPGlobal.enableUpdateNotification = enableUpdateNotification;
        IPGlobal.enableDepthClampForPortalRendering = useDepthClampForPortalRendering;
        BlockPortalShape.defaultLengthLimit = regularPortalLengthLimit;
        IPGlobal.maxNormalPortalRadius = Math.max(regularPortalLengthLimit / 2, 16);
        IPGlobal.chunkPacketDebug = chunkPacketDebug;
        IPGlobal.saveMemoryInBufferPack = saveMemoryInBufferPack;

        Helper.LOGGER.info("iPortal Config Applied");
    }

    public boolean shouldDisplayWarning(String warningKey) {
        return enableWarning && !disabledWarnings.contains(warningKey);
    }
}
