# Immersive Portals: NeoForge 1.21.1 -> 26.1 Porting Plan

## Overview

This mod has ~523 Java files, 300+ mixins, and deeply hooks into Minecraft's rendering, networking, chunk loading, and entity systems. The port spans **7 major NeoForge versions** (21.2, 21.4, 21.5, 21.6, 21.9, 21.11, 26.1), each with significant breaking changes.

The plan is organized into **phases** that can be independently compiled and tested before moving on. Each phase targets a specific subsystem so regressions are caught early.

---

## Pre-Work: Reference Materials

For each version, consult ChampionAsh5357's porting primers (linked from each release blog post) for the full list of renames and moved methods. The release notes only cover highlights.

---

## Phase 0: Build System & Project Skeleton
**Goal**: Project compiles with empty/stubbed mod classes against NeoForge 26.1.
**Test**: `./gradlew build` succeeds (ignoring mod code errors).

### 0.1 Gradle & Plugin Updates
- [ ] Update to **Gradle 9.1.0+** (gradle-wrapper.properties)
- [ ] Update NeoGradle plugin to **7.1.21+** (or switch to ModDevGradle 2.0.141+)
- [ ] Set `java.toolchain.languageVersion = JavaLanguageVersion.of(25)` (Java 25 required for 26.1)
- [ ] Update NeoForge dependency to `26.1.x` in `gradle.properties`
- [ ] Remove Parchment mappings (optional, but obfuscation is gone in 26.1)
- [ ] Remove `additionalRuntimeClasspath` usages if any (disallowed since 21.9)
- [ ] Update `neoforge.mods.toml` -> check if format changed; update `loaderVersion` range

### 0.2 Data Generation Run Config
- [ ] Rename `data` run type to `clientData` (changed in 21.4)
- [ ] Split `GatherDataEvent` listeners into `GatherDataEvent.Client` / `GatherDataEvent.Server` if applicable

### 0.3 Dependency Updates
- [ ] Update or temporarily remove all third-party dependencies (Sodium, Iris, Pehkui, etc.) — they may not have 26.1 builds yet
- [ ] **Remove Cloth Config / AutoConfig dependency entirely** — no 26.1 version exists; will be replaced with NeoForge's native config system (see Phase 2.5)
- [ ] Remove `implementation "maven.modrinth:cloth-config:15.0.140+neoforge"` from `build.gradle`
- [ ] Comment out compatibility modules (`compat/`) that depend on unavailable mods
- [ ] Keep the mod compilable by stubbing missing compat interfaces

**Test checkpoint**: `./gradlew build` compiles the build scripts and resolves dependencies (mod code will have errors — that's Phase 1+).

---

## Phase 1: Mechanical Renames & Import Fixes
**Goal**: Fix all compilation errors caused by renames across versions.
**Test**: `./gradlew build` compiles all source files.

### 1.1 ResourceLocation -> Identifier (from 21.11)
This is the single largest mechanical change — affects nearly every file.
- [ ] Find-and-replace `ResourceLocation` -> `Identifier` in all Java files
- [ ] Replace `ResourceLocation.fromNamespaceAndPath` -> `Identifier.fromNamespaceAndPath`
- [ ] Update imports throughout
- [ ] Update any string references in mixin configs or resource files

### 1.2 Nullability Annotations (from 21.11)
- [ ] Replace `javax.annotation.Nullable` -> `org.jspecify.annotations.Nullable`
- [ ] Fix type-use annotation placement: `@Nullable Map.Entry` -> `Map.@Nullable Entry`
- [ ] Replace `javax.annotation.Nonnull` with appropriate JSpecify equivalent

### 1.3 FML API Updates (from 21.9)
- [ ] `FMLEnvironment.dist` -> `FMLEnvironment.getDist()`
- [ ] `FMLEnvironment.production` -> `FMLEnvironment.isProduction()`
- [ ] `FMLLoader.getGamePath()` -> `FMLLoader.getCurrent().getGameDir()`
- [ ] Check all FML state access patterns

### 1.4 Registry API Renames (from 21.2)
- [ ] `RegistryAccess.registry(...)` -> `RegistryAccess.lookup(...)`
- [ ] `RegistryAccess.registryOrThrow(...)` -> `RegistryAccess.lookupOrThrow(...)`
- [ ] `Registry.getHolder(...)` -> `Registry.get(...)`
- [ ] `Registry.getHolderOrThrow(...)` -> `Registry.getOrThrow(...)`
- [ ] `registry.get(resourceLocation)` -> `registry.getValue(resourceLocation)` where applicable

### 1.5 ChunkPos Changes (from 26.1)
- [ ] `new ChunkPos(blockPos)` -> `ChunkPos.containing(blockPos)`
- [ ] `ChunkPos.asLong(...)` -> `ChunkPos.pack(...)`
- [ ] `new ChunkPos(packedLong)` -> `ChunkPos.unpack(packedLong)`

### 1.6 Util Class & Miscellaneous Renames (from 21.11)
- [ ] Check all usages of `Util` class — may have been renamed/moved
- [ ] Audit `ServerLevel` vs `Level` method access (many methods moved to `ServerLevel` in 21.2)
- [ ] Add `instanceof ServerLevel serverLevel` guards where needed

**Test checkpoint**: `./gradlew build` compiles. The game will NOT load yet (registration, rendering, serialization are all broken), but the code compiles.

---

## Phase 2: Registration System
**Goal**: All blocks, items, entities, chunk generators, biome sources, and creative tabs register correctly.
**Test**: Game launches to title screen without registration crashes.

### 2.1 Block Registration (from 21.2)
- [ ] Update `BlockBehaviour.Properties` to include `setId(ResourceKey)` or use `DeferredRegister.Blocks.registerBlock`
- [ ] Files: `IPModMain.java`, `PeripheralModMain.java` (nether portal block, portal helper block)

### 2.2 Item Registration (from 21.2)
- [ ] Update `Item.Properties` to include `setId(ResourceKey)` or use `DeferredRegister.Items.registerItem`
- [ ] Block items: call `useBlockDescriptionPrefix()` on properties
- [ ] Files: `PeripheralModMain.java` (portal wand, command stick, portal helper)

### 2.3 BlockEntityType Changes (from 21.2)
- [ ] Replace `BlockEntityType.Builder.of(...).build(null)` with `new BlockEntityType<>(...)`
- [ ] Check if mod has any block entities (search codebase)

### 2.4 Entity Type Registration
- [ ] Verify all 10 entity types still register correctly with updated API
- [ ] Check `EntityType.Builder` API changes across versions

### 2.5 Chunk Generator & Biome Source Registration
- [ ] Verify `ErrorTerrainGenerator`, `NormalSkylandGenerator`, `ChaosBiomeSource` registration

### 2.6 Creative Tab Registration
- [ ] Verify creative tab registration API compatibility

### 2.7 Command Argument Types
- [ ] Verify `SubCommandArgumentType`, `TimingFunctionArgumentType`, `AxisArgumentType` registration

### 2.8 Key Mapping Categories (from 21.9)
- [ ] Convert key mapping category strings to `KeyMapping.Category` records
- [ ] Register categories via `RegisterKeyMappingsEvent.registerCategory`

**Test checkpoint**: `./gradlew runClient` — game launches, mod loads, check `/portal` command exists, check creative tab has items.

---

## Phase 2.5: Replace Cloth Config with NeoForge Config
**Goal**: All configuration loads, saves, and the in-game config screen works — using only NeoForge's native config system.
**Test**: Launch game, change config values in-game and via file, verify they persist and take effect.

Cloth Config / AutoConfig has no 26.1 build. Replace it entirely with NeoForge's built-in `ModConfigSpec` system.

### Current Architecture (to be replaced)
- `IPConfig.java` — single class with ~40 fields, annotated with AutoConfig annotations (`@Config`, `@ConfigEntry.Category`, `@ConfigEntry.BoundedDiscrete`, `@ConfigEntry.Gui.Excluded`, etc.)
- `IPGlobal.configHolder` — stores `ConfigHolder<IPConfig>` from AutoConfig
- Access pattern everywhere: `IPConfig.getConfig().fieldName`
- `onConfigChanged()` syncs config fields to `IPGlobal` static fields at runtime
- `IPConfigGUI.java` — creates config screen via `AutoConfig.getConfigScreen()`
- Serialized to `config/immersive_portals.json` via `GsonConfigSerializer`

### 2.5.1 Create NeoForge Config Spec
- [ ] Create a new config class using `NeoForgeConfigSpec.Builder`
- [ ] Split into **CLIENT** and **COMMON** config types (NeoForge convention):
  - **CLIENT config** (~14 visible + ~11 hidden fields): `maxPortalLayer`, `lagAttackProof`, `enableCrossPortalSound`, `pureMirror`, `renderYourselfInPortal`, `correctCrossPortalEntityRendering`, `reducedPortalRendering`, `netherPortalOverlay`, `enableNetherPortalEffect`, `enableClientPerformanceAdjustment`, `compatibilityRenderMode`, `clientTolerantVersionMismatchWithServer`, `sharedBlockMeshBufferOptimization`, `enableClippingMechanism`, `visibilityPrediction`, `useDepthClampForPortalRendering`, `enableCrossPortalView`, `portalRenderLimit`, `doCheckGlError`, `shaderpackWarning`, `portalWandCursorAlignment`, `saveMemoryInBufferPack`, `initialScreenShown`
  - **COMMON config** (~9 visible + ~9 hidden fields): `netherPortalMode`, `endPortalMode`, `enableMirrorCreation`, `enableWarning`, `lightVanillaNetherPortalWhenCrouching`, `enableServerPerformanceAdjustment`, `enableDatapackPortalGen`, `indirectLoadingRadiusCap`, `regularPortalLengthLimit`, `scaleLimit`, `easeCreativePermission`, `easeCommandStickPermission`, `portalsChangeGravityByDefault`, `portalWandUsableOnSurvivalMode`, `portalSearchingRange`, `serverSideNormalChunkLoading`, `teleportationDebug`, `looseMovementCheck`, `chunkPacketDebug`, `enableImmPtlChunkLoading`, `serverTolerantVersionMismatchWithClient`, `serverRejectClientWithoutImmPtl`, `serverTeleportLogging`, `enableCrossPortalInteraction`, `disabledWarnings`, `dimStackPreset`
- [ ] Use `NeoForgeConfigSpec.Builder` methods:
  - `.comment()` for tooltips (replaces `@ConfigEntry.Gui.Tooltip`)
  - `.defineInRange()` for bounded numerics (replaces `@ConfigEntry.BoundedDiscrete`)
  - `.defineEnum()` for enum fields (replaces `@ConfigEntry.Gui.EnumHandler`)
  - `.define()` for booleans and strings
  - `.push()` / `.pop()` for categories

### 2.5.2 Register Configs
- [ ] In `IPModEntry.java` constructor, register configs:
  ```java
  container.registerConfig(ModConfig.Type.CLIENT, IPClientConfig.SPEC);
  container.registerConfig(ModConfig.Type.COMMON, IPCommonConfig.SPEC);
  ```
- [ ] Remove all AutoConfig registration from `IPModMain.loadConfig()`
- [ ] Remove `IPGlobal.configHolder` field (was `ConfigHolder<IPConfig>`)

### 2.5.3 Update Access Pattern
- [ ] The existing pattern `IPConfig.getConfig().fieldName` is used in **~30+ files** across the codebase
- [ ] Replace with direct `ForgeConfigSpec.ConfigValue.get()` calls, e.g.:
  - `IPConfig.getConfig().maxPortalLayer` -> `IPClientConfig.maxPortalLayer.get()`
  - `IPConfig.getConfig().netherPortalMode` -> `IPCommonConfig.netherPortalMode.get()`
- [ ] Alternatively, keep a thin `IPConfig` facade class with static getter methods that delegate to the NeoForge config values, minimizing changes across the codebase
- [ ] Update `onConfigChanged()` logic — NeoForge fires `ModConfigEvent.Loading` and `ModConfigEvent.Reloading` events; listen to these to sync values to `IPGlobal` statics
- [ ] Key files to update (all files that call `IPConfig.getConfig()`):
  - `IPModMain.java`, `IPModMainClient.java`, `IPModEntryClient.java`
  - `Portal.java`, `ServerTeleportationManager.java`
  - `ImmPtlChunkTickets.java`, `GcMonitor.java`
  - `ClientDebugCommand.java`, `IPortalInitialScreen.java`
  - `PortalWandInteraction.java`, `DimStackManagement.java`
  - `MixinMinecraft.java` (mixin that reads config)
  - All other files referencing `IPConfig.getConfig()`

### 2.5.4 Config Screen (GUI)
- [ ] Delete `IPConfigGUI.java` (was `AutoConfig.getConfigScreen()`)
- [ ] Delete or gut `IPModMenuConfigEntry.java`
- [ ] NeoForge provides a built-in config screen accessible from the Mods menu — no custom GUI code needed if using `ModConfigSpec` correctly
- [ ] If a custom screen is desired later, it can be registered via `IConfigScreenFactory` on the mod container, but this is optional

### 2.5.5 Config File Migration
- [ ] Old format: `config/immersive_portals.json` (Gson/AutoConfig)
- [ ] New format: `config/immersive_portals-client.toml` and `config/immersive_portals-common.toml` (NeoForge TOML)
- [ ] Consider adding one-time migration logic to read old JSON and apply values to new TOML, or just document the change for users

### 2.5.6 Cleanup
- [ ] Remove all `me.shedaniel.autoconfig.*` imports from all files
- [ ] Remove all `me.shedaniel.clothconfig2.*` imports if any
- [ ] Remove `@Config`, `@ConfigEntry.*`, `implements ConfigData` from `IPConfig.java`
- [ ] Remove the old `IPConfig` class once the new config is in place (or repurpose it)

**Test checkpoint**: Launch game. Open Mods menu -> Immersive Portals -> Config. Change `maxPortalLayer` to 3, restart. Verify the value persists in the TOML file and takes effect in-game. Test both client and common config values.

---

## Phase 3: Serialization & NBT
**Goal**: All entity/block data saves and loads correctly.
**Test**: Place a portal, save & reload world, portal persists.

### 3.1 NBT API Changes (from 21.5)
- [ ] NBT tag classes are now sealed/final — remove any direct type references
- [ ] Update `CompoundTag` value access to use `Optional`-wrapped returns or `get*Or` fallback methods
- [ ] Use `CompoundTag.store`/`read` with `Codec`/`MapCodec` where appropriate

### 3.2 ValueInput / ValueOutput Serialization (from 21.6)
- [ ] Replace all `saveAdditional(CompoundTag, HolderLookup.Provider)` -> `saveAdditional(ValueOutput)`
- [ ] Replace all `loadAdditional(CompoundTag, HolderLookup.Provider)` -> `loadAdditional(ValueInput)`
- [ ] Update custom serialization to use `ValueIOSerializable` instead of `INBTSerializable`
- [ ] Key files:
  - `Portal.java` and all portal subclasses (save/load portal state)
  - `PortalExtension.java`
  - `PortalState.java`
  - `GlobalPortalStorage.java`
  - `ReadPortalDataEvent.java` / `WritePortalDataEvent.java`
  - Any block entities

### 3.3 ItemStack Templates (from 26.1)
- [ ] Check if mod creates `ItemStack` instances before registries load — convert to `ItemStackTemplate`
- [ ] Update any recipe or data file references

**Test checkpoint**: Create world, place portals (nether, end, mirror), save, reload — all portals survive. Test dimension stack configuration persistence.

---

## Phase 4: Networking
**Goal**: Client-server communication works for all packet types.
**Test**: Join a server, portals render and teleportation works.

### 4.1 Payload System Review
- [ ] Verify `CustomPacketPayload` API hasn't changed (check 21.2+ changes)
- [ ] Update `RegisterPayloadHandlersEvent` usage if API changed
- [ ] Files: `Payloads.java`, `ImmPtlNetworking.java`, `ImmPtlNetworkConfig.java`

### 4.2 Packet Redirection
- [ ] `PacketRedirection.java` intercepts vanilla packets — verify vanilla packet class names/structures haven't changed
- [ ] This is mixin-dependent; coordinate with Phase 7 (Mixins)

### 4.3 Configuration Phase Packets
- [ ] Verify `S2CConfigStartPacket` / `C2SConfigCompletePacket` still work with updated handshake

**Test checkpoint**: Start dedicated server + client, connect, verify no network errors in log. Test teleportation through a portal.

---

## Phase 5: Rendering (Client-Side) — THE BIG ONE
**Goal**: Portals render correctly with see-through effect.
**Test**: Stand near a portal, see the destination world through it.

This is the most complex phase due to continuous rendering API churn across 7 versions. The mod has a custom framebuffer-based portal rendering pipeline, shader integration, and deep hooks into the chunk rendering system.

### 5.1 Core Shader / RenderPipeline Migration (from 21.5)
- [ ] Core shader JSONs removed — replace with `RenderPipeline` definitions in code
- [ ] Update all `RenderType` usages
- [ ] Files: `src/main/resources/assets/immersive_portals/shaders/core/` — these shader JSON files need to be converted to in-code `RenderPipeline` definitions
- [ ] `ShaderCodeTransformation.java` — likely needs major rewrite
- [ ] Blend mode flag values -> `BlendFunction` enums

### 5.2 OpenGL Abstraction (from 21.5)
- [ ] Replace direct `GlStateManager` / GL calls with new abstraction layer
- [ ] `VertexBuffer` now draws via `RenderPipeline` or `RenderType`
- [ ] `GpuTexture` replaces direct texture objects
- [ ] Files: `SecondaryFrameBuffer.java`, `QueryManager.java`, framebuffer classes in `/render/framebuffer/`

### 5.3 RenderType Class Split (from 21.11)
- [ ] Vanilla render types moved from `RenderType` to `RenderTypes` class
- [ ] Update all references

### 5.4 Entity Renderer -> Render State Pattern (from 21.9)
- [ ] Entity renderers must now submit to `SubmitNodeCollector` instead of `MultiBufferSource`
- [ ] Portal entity renderer needs `createRenderState()`, `extractRenderState()`, `submit()` methods
- [ ] Files: Entity renderer registration in `IPModEntryClient.java`
- [ ] `CrossPortalEntityRenderer.java` — cross-portal entity rendering

### 5.5 GuiGraphics -> GuiGraphicsExtractor (from 26.1)
- [ ] Rename all `GuiGraphics` -> `GuiGraphicsExtractor`
- [ ] `Screen#render` -> `Screen#extractRenderState`
- [ ] `Screen#renderBackground` -> `Screen#extractBackground`
- [ ] `AbstractContainerScreen#renderBg` -> `Screen#extractBackground`
- [ ] `AbstractContainerScreen#renderLabels` -> `AbstractContainerScreen#extractLabels`
- [ ] Files: All GUI screens in `/dim_stack/` (DimStackScreen, SelectDimensionScreen, DimStackEntryEditScreen, etc.)

### 5.6 GUI Alpha Values (from 21.6)
- [ ] All string/text rendering needs alpha: `0xffffff` -> `0xffffffff`
- [ ] Sprite blitting: `RenderType::guiTextured` -> `RenderPipelines.GUI_TEXTURE`

### 5.7 GuiGraphics.blit Changes (from 21.2)
- [ ] `blit` now takes `Function<ResourceLocation, RenderType>` as first parameter
- [ ] Pass `RenderType::guiTextured` (then later `RenderPipelines.GUI_TEXTURE` per 21.6)

### 5.8 BakedQuad Changes (from 21.11)
- [ ] `BakedQuad` no longer uses `int[]` — has explicit vertex fields
- [ ] If mod constructs/manipulates BakedQuads, update to new API
- [ ] Consider using new `MutableQuad` helper (26.1)

### 5.9 Model System Changes (from 21.5)
- [ ] Check if mod has custom model loaders or BakedModel implementations
- [ ] Update to new model discovery/parsing/instantiation API

### 5.10 Portal Rendering Pipeline
- [ ] `PortalRenderer.java` — main orchestrator, likely needs significant updates
- [ ] `RendererUsingFrameBuffer.java` — framebuffer-based rendering
- [ ] `RendererUsingStencil.java` — stencil-based rendering
- [ ] `TransformationManager.java` — coordinate transforms
- [ ] `FrustumCuller.java` — frustum culling
- [ ] `VisibleSectionDiscovery.java` — section visibility
- [ ] `CrossPortalViewRendering.java` — multi-portal view rendering
- [ ] Context management classes in `/render/context_management/`
- [ ] Optimization classes in `/render/optimization/`

### 5.11 RenderHighlightEvent Removal (from 21.9)
- [ ] Replace `RenderHighlightEvent` with `ExtractBlockOutlineRenderStateEvent` + `CustomBlockOutlineRenderer`
- [ ] Check if mod uses this for cross-portal block highlighting

### 5.12 Client Mod Init Timing (from 21.5)
- [ ] `@Mod` entrypoints now constructed before `Minecraft` instance exists
- [ ] Move any `Minecraft.getInstance()` calls from constructors to `FMLClientSetupEvent`
- [ ] Files: `IPModEntryClient.java`, `IPModEntry.java`

**Test checkpoint**: Launch client, create a world, place a portal — verify you can see through it. Test stencil and framebuffer renderers. Test portal overlay effects. Check all GUI screens render correctly.

---

## Phase 6: Gameplay & Content Systems
**Goal**: All gameplay features work (teleportation, collision, block interaction, items, dimensions).
**Test**: Full gameplay test — walk through portals, use items, interact across portals.

### 6.1 Equipment / Item Changes (from 21.5)
- [ ] `SwordItem`, `DiggerItem`, `ArmorItem` removed — not likely relevant for this mod's items
- [ ] Check `PortalWandItem`, `CommandStickItem`, `PortalHelperItem` for any base class changes
- [ ] Update `Item.Properties` with data components if needed

### 6.2 ServerLevel Method Migrations (from 21.2)
- [ ] Many methods moved from `Level` to `ServerLevel`
- [ ] Audit all `Level` method calls in:
  - `ServerTeleportationManager.java`
  - `ImmPtlChunkTracking.java`
  - `WorldInfoSender.java`
  - `EntitySync.java`
  - `BlockManipulationServer.java`
  - `CollisionHelper.java`

### 6.3 DataComponentGetter (from 21.5)
- [ ] New abstraction for querying components on block entities/entities
- [ ] Update `applyImplicitComponents` / `collectImplicitComponents` if used

### 6.4 Recipe System (from 21.2)
- [ ] If mod has recipes, update to new `RecipeDisplay` system
- [ ] Update ingredient format (holder set format)

### 6.5 Dimension Stack & Alternate Dimensions
- [ ] Verify dimension type definitions still load
- [ ] Test dimension stack GUI and configuration
- [ ] Verify chunk generators work with updated APIs

### 6.6 Commands
- [ ] Verify all `/portal` subcommands work
- [ ] Test portal animation commands
- [ ] Test debug commands

**Test checkpoint**: Full gameplay loop — create world with dimension stack, build nether portal, walk through, use portal wand, break mirrors, verify cross-portal collision and block interaction.

---

## Phase 7: Mixins (Throughout All Phases)
**Goal**: All 300+ mixins target correct classes, methods, and fields.
**Test**: No mixin application errors at startup; all hooked behaviors work.

This is not truly a separate phase — mixin fixes must happen alongside each other phase. However, it's called out separately because of its scale and complexity.

### 7.1 Mixin Audit Strategy
The mod has ~300 mixins across 5 config files. Many will break due to:
- Method signature changes (new parameters, return types)
- Method renames (obfuscation removal in 26.1 means intermediary names change)
- Class moves (e.g., methods moved from `Level` to `ServerLevel`)
- Removed methods/fields
- New render state pattern replacing direct render calls

**Approach**:
1. Attempt to compile and note every mixin that fails
2. Group failures by root cause (rename, signature change, removal)
3. Fix in batches by cause type

### 7.2 Rendering Mixins (~68 client mixins) — Highest Risk
These hook into the most-changed subsystems:
- [ ] `MixinLevelRenderer` — level rendering completely restructured in 21.9
- [ ] `MixinGameRenderer` — core rendering pipeline
- [ ] `MixinCamera` — camera transformations
- [ ] `MixinEntityRenderDispatcher` — entity rendering
- [ ] `MixinSectionRenderDispatcher` / `MixinRenderSection` — chunk rendering
- [ ] `MixinProgram` / `MixinShaderInstance` — shaders removed/replaced
- [ ] `MixinMainTarget` / `MixinRenderTarget` — framebuffer management
- [ ] Particle system mixins
- [ ] Frustum culling mixins

### 7.3 Networking Mixins
- [ ] `MixinCustomPayloadPacket` — packet structure may have changed
- [ ] `MixinServerConfiguration` — configuration phase changes

### 7.4 Chunk System Mixins (~10+)
- [ ] `MixinChunkMap` — chunk tracking
- [ ] `MixinDistanceManager` — distance management
- [ ] `MixinPlayerChunkSender` — chunk sending

### 7.5 Entity/Collision Mixins (~15+)
- [ ] `MixinEntity` — entity base class
- [ ] `MixinPlayer` / `MixinServerPlayer` — player classes
- [ ] Projectile, minecart, fishing hook mixins

### 7.6 Peripheral Mixins (~27)
- [ ] Alternate dimension mixins (ChunkAccess, ChunkGenerator, etc.)
- [ ] Nether/End portal overrides
- [ ] GUI mixins (CreateWorldScreen, etc.)

### 7.7 Duck Interfaces
- [ ] All duck interfaces (in `/ducks/`) expose private fields via mixin — verify field names still match
- [ ] With obfuscation removed in 26.1, field names will be the actual Mojang names

### 7.8 Access Transformers
- [ ] Review all 11 access transformer entries in `accesstransformer.cfg`
- [ ] Verify target classes/fields/methods still exist with same names
- [ ] With deobfuscation in 26.1, AT targets may need updating to use real names

**Test checkpoint**: Game launches without mixin errors. Test each major system: rendering, chunk loading, networking, collision, teleportation.

---

## Phase 8: Compatibility Modules
**Goal**: Mod works alongside other mods.
**Test**: Launch with Sodium, Iris, Pehkui installed (if available for 26.1).

### 8.1 Sodium Compatibility
- [ ] `/compat/sodium_compatibility/` — update for Sodium 26.1 APIs
- [ ] Sodium mixins in `imm_ptl_compat.mixins.json`

### 8.2 Iris Compatibility
- [ ] `/compat/iris_compatibility/` — update for Iris 26.1 APIs

### 8.3 Pehkui Integration
- [ ] `PehkuiInterfaceInitializer.java` — update scale API

### 8.4 Other Mod Compat
- [ ] Gravity Changer, Requiem, etc.
- [ ] Only port these when the target mods have 26.1 versions

**Test checkpoint**: Launch with compat mods, verify no crashes, test basic integration.

---

## Phase 9: Polish & Release
**Goal**: Production-ready release.

### 9.1 Configuration
- [ ] Verify all ~40 config options work correctly with NeoForge config system
- [ ] Test config GUI from Mods menu
- [ ] Verify client vs common config separation is correct (client-only values don't appear on server)

### 9.2 Language Files
- [ ] Check for any new translation keys needed
- [ ] Verify existing translations load

### 9.3 Data Generation
- [ ] Run data generation, verify output
- [ ] Update any data files (dimension types, etc.)

### 9.4 Testing Matrix
- [ ] Singleplayer: basic portal creation and traversal
- [ ] Dedicated server: multiplayer portal sync
- [ ] Dimension stack: custom dimension configuration
- [ ] All portal types: nether, end, mirror, breakable, global, world-wrapping
- [ ] Cross-portal: collision, block breaking/placing, entity rendering, sound
- [ ] Portal animations
- [ ] Portal wand tool
- [ ] Performance: no major regressions

---

## Risk Assessment

| Area | Risk | Reason |
|------|------|--------|
| **Rendering** | **CRITICAL** | 7 versions of rendering API churn; mod has custom framebuffer pipeline |
| **Mixins** | **CRITICAL** | 300+ mixins into constantly-changing internals |
| **Chunk System** | **HIGH** | Deep hooks into chunk loading/sending/tracking |
| **Networking** | **MEDIUM** | Packet redirection is fragile; payload API relatively stable |
| **Serialization** | **MEDIUM** | CompoundTag -> ValueInput/ValueOutput is mechanical but touches all entities |
| **Config (Cloth->NeoForge)** | **MEDIUM** | ~40 fields, ~30+ files to update access pattern, but straightforward |
| **Registration** | **LOW** | Mostly mechanical updates |
| **Renames** | **LOW** | ResourceLocation -> Identifier is tedious but safe |

---

## Recommended Execution Order

```
Phase 0 (Build)
    |
Phase 1 (Renames) -- can be done with find-and-replace tools
    |
Phase 2 (Registration) + Phase 2.5 (Config: Cloth->NeoForge) + Phase 3 (Serialization) -- parallel
    |
Phase 7.1-7.5 (Mixin audit, fix compile errors)
    |
Phase 4 (Networking)
    |
Phase 5 (Rendering) -- longest phase, do incrementally
    |
Phase 6 (Gameplay)
    |
Phase 7.6-7.8 (Remaining mixins, ATs)
    |
Phase 8 (Compat) -- only when target mods available
    |
Phase 9 (Polish)
```

---

## Estimated Scope

- **~523 Java files** to audit/update
- **~300 mixins** to verify/fix
- **~11 access transformers** to verify
- **5 mixin config files** to update
- **Rendering pipeline** near-complete rewrite likely
- **Serialization** touching every entity class

This is a substantial port. The rendering changes alone (Phase 5) may take as long as all other phases combined due to the fundamental pipeline restructuring across versions 21.5, 21.9, 21.11, and 26.1.
