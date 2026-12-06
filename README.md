# Eaglercraft 1.12.2 UPDATED
Added Eagler r3 TeaVM
# TASK: Bug-fix pass on an Eaglercraft 1.12.2 (EaglercraftX-style) workspace

You are an autonomous coding agent. Fix ONLY the bugs listed in section 4. Do NOT add features, ports, optimizations, settings, UI, or protocol changes, and do not refactor or reformat unrelated code. The workspace was recently moved to eagler-teavm r3 (TeaVM 0.12.1); keep that build setup untouched.

---

## 1. Ground rules

1. **Minimal, targeted diffs.** Smallest change that fixes the root cause. No drive-by cleanups, renames or import reordering.
2. **Verify before you fix.** For each item, locate the code, explain (1-3 sentences) why the bug happens, and only then edit. If you cannot find evidence the bug exists (code already matches vanilla 1.12.2, or the feature does not exist here), mark it `NOT PRESENT` or `NOT APPLICABLE` and move on. Never invent code just to have something to change.
3. **Vanilla 1.12.2 is the reference.** Unless the item says it is a *vanilla bug*, the correct behaviour is exactly vanilla 1.12.2 (MCP names). For the vanilla-bug items, fix the bug and keep all other behaviour identical.
4. **Names are hints.** Class and field names below are 1.12.2 MCP names. Eaglercraft renames or moves things (for example `net.lax1dude.eaglercraft.*`, `EagRuntime`, `EaglercraftGPU`, `GlStateManager`, `PlatformOpenGL`). Use grep or search to find the real location; do not assume paths.
5. **Runtime compatibility.** Client code runs on three runtimes: TeaVM JS (`src/teavm`), TeaVM WASM GC (`src/wasm-gc-teavm`) and the desktop runtime (`desktopRuntime`). Do not use: reflection, `Class.forName`, threads outside the existing abstractions, `java.nio.file`, `javax.*`, `java.awt`, `String.format` tricks that depend on locale, or any JDK API missing from TeaVM's classlib. Prefer APIs already used elsewhere in the codebase. Shared game code lives in `src/main/java`, `src/game/java`, `src/protocol-game/java`.
6. **Threading model.** Singleplayer runs the integrated server in a separate worker. Client and server talk through IPC packets, not shared memory. Do not read server objects from client code or the reverse.
7. **Do not edit** generated files, `build/` output, `javascript/`, `buildtools/`, binary assets, the `.epk`, or gradle wrapper files.
8. **Build after every group** (see section 3). Fix every compile error you introduce before moving on.
9. **Do not touch EaglerXServer.** The server (EaglerXServer, a separate project) contains only proxy/protocol/plugin code and no entity logic. If a multiplayer bug appears to need a server change, report it instead of changing anything.

---

## 2. Workflow

**Phase 0 - Recon (no edits).**
- Print the repo layout (`src/*` roots) and find: the packet handler `NetHandlerPlayClient`, `NetHandlerPlayServer`, `WorldClient`, `WorldServer`, `World`, `Chunk`, `EntityTracker`/`EntityTrackerEntry`, `Bootstrap`, `GameSettings`, `SoundHandler`/`SoundManager`, the integrated-server worker code (`EaglerIntegratedServer*`, `IntegratedServer*`, `SingleplayerServerController`, IPC packet classes), the TPS stats screen code, `GuiOverlayDebug`, relay code (`RelayManager`, relay GUI), skin code (`SkinManager`, `EaglerSkinTexture`, `ImageBufferDownload`), and `PlatformOpenGL` / `EaglercraftGPU` / `GlStateManager`.
- Note which items depend on a feature that does not exist here (shared worlds, relays) and pre-mark them `NOT APPLICABLE`.

**Phase 1 - Fix in the groups of section 4, in order A to E.** For each item write down:
`Item # / Root cause / Files + methods changed / How I verified`.

**Phase 2 - Final report.** A table: item, status (`FIXED`, `ALREADY OK`, `NOT PRESENT`, `NOT APPLICABLE`, `COULD NOT LOCATE`, `NEEDS RUNTIME TEST`), files changed, one-line explanation. Then list anything you were unsure about.

---

## 3. Build and verification

- Root project: `./gradlew compileJava` (Java 17+). If shared code was touched, also run `cd wasm_gc_teavm && ./gradlew generateWasmGC` (slow; run once per group at most).
- You cannot launch the game, so verification is by (a) compiling, (b) re-reading your change against vanilla 1.12.2 behaviour, and (c) tracing the call path from the trigger (packet, GUI click, tick) to the symptom. State clearly in the report which fixes need an in-game test.
- Search the whole codebase for other copies of any pattern you fix (for example the same bug in both `src/main/java` and `src/game/java`, or in both client and server paths).

---

## 4. Bugs to fix

Each entry: **Symptom**, **Where to look**, **Likely causes** (hypotheses to check, not facts).

### Group A - Crashes and game logic

**A1. Lingering potions crash.**
Symptom: throwing or using a lingering potion crashes the client or server.
Where: `EntityAreaEffectCloud` (`onUpdate`, particle spawning, effect application, NBT read/write), `RenderAreaEffectCloud` / entity render registration in `RenderManager`, `ItemLingeringPotion`, `PotionUtils` (`getColor`, `getEffectsFromStack`), `ItemColors` potion tint, `EntityPotion`.
Likely: null `PotionType` or empty effect list reaching `PotionUtils.getColor`; renderer not registered for `EntityAreaEffectCloud`; particle type or arguments invalid (`EnumParticleTypes` argument count, `SPacketParticles` / `getArgumentCount`); missing `EntityList` registration; a collection modified while iterating in `onUpdate`.

**A2. `/give` command broken.**
Where: `CommandGive` (`execute`, `getTabCompletions`), `CommandBase.getItemByText`, `parseInt` for amount and metadata, `JsonToNBT.getTagFromJson`, `NBTException` handling, `ItemStack` creation with a tag.
Likely: item lookup by `ResourceLocation` failing (case or `minecraft:` prefix), tag parsing using unsupported regex or `Pattern` features, wrong argument index when a data tag is present, exception swallowed or rethrown as a crash, item given but not added to the inventory or dropped.

**A3. Chunk reset bug.**
Symptom: chunks revert to an older or regenerated state (lost edits).
Where: `ChunkProviderServer` (`queueUnload`, `unloadQueuedChunks`, `saveChunks`, `saveChunkData`), `AnvilChunkLoader` / the Eagler chunk loader (`saveChunk`, `writeChunkToNBT`, `loadChunk`), `Chunk.needsSaving` / `isModified` / `setModified`, dirty tracking after `setBlockState`, the virtual filesystem write path.
Likely: chunk saved before its dirty flag is set, or flag cleared before the async write finishes; unload and save racing; saving skipped when `needsSaving(false)`; a chunk unloaded then reloaded from stale pending-write data; `isTerrainPopulated` / `isLightPopulated` or inhabited time not persisted so the chunk regenerates.

**A4. World conversion list broken.**
Where: world selection / world conversion screens (`GuiWorldSelection`, `GuiSelectWorld`, any "convert worlds" or "old worlds" GUI), `EaglerSaveFormat` / `SaveFormatOld` / `ISaveFormat.getSaveList`, `isOldMapFormat`, `convertMapFormat`.
Likely: list not populated (empty because of a filter), not refreshed after conversion or deletion, wrong entry selected, or the conversion thread/progress screen not returning to the list.

**A5. Achievements / advancements broken.**
In 1.12 "achievements" are advancements. Where: `GuiScreenAdvancements`, `AdvancementTabGui`, `AdvancementEntryGui`, `ClientAdvancementManager`, `AdvancementManager` / `PlayerAdvancements` (server, JSON loading from the resource pack), `SPacketAdvancementInfo`, `CPacketSeenAdvancements`, `GuiToast` / `AdvancementToast`; also `GuiStats` and `StatList` for statistics tabs.
Likely: advancement JSON not found or failing to parse (resource path, `ResourceLocation` casing, JSON library behaviour), criteria or display icons null, tab layout or scroll math wrong, packet handler not updating the client tree, toast not queued.

**A6. Recipe book broken.**
Where: `GuiRecipeBook`, `GuiButtonRecipe`, `GuiRecipeOverlay`, `RecipeBookClient` / `RecipeBook`, `RecipeList`, `CraftingManager` (recipe JSON loading and ids), `SPacketRecipeBook`, `CPacketRecipeInfo`, `CPacketPlaceRecipe`, the recipe-related handlers in `NetHandlerPlayServer`, `ServerRecipeBookHelper`, `ContainerWorkbench` / `ContainerPlayer` recipe slot logic.
Likely: recipes missing because JSON loading fails or ids mismatch; `RecipeList.canFit` / `isCraftable` logic broken; filter and tab state not saved; click-to-place not moving items; unlock packets not applied to the client book; book not opening or not toggling.

**A7. Fireball crash.**
Where: `EntityFireball`, `EntityLargeFireball`, `EntitySmallFireball`, `RenderFireball` (scale and texture), render registration, `ProjectileHelper.forwardsRaycast`, `Explosion` call from `onImpact`, `EntityGhast` firing code, `ItemFireball`, `EntityList` ids and spawn packet type.
Likely: null `shootingEntity` dereferenced on impact or in the explosion, renderer missing, invalid spawn object type, or `EntityLargeFireball.explosionPower` not read from NBT.

**A8. Command blocks broken.**
Where: `TileEntityCommandBlock`, `CommandBlockBaseLogic` (`trigger`, `setCommand`, `setLastOutput`), `GuiCommandBlock`, `CPacketUpdateCommandBlock`, `CPacketUpdateCommandBlockMinecart`, `NetHandlerPlayServer.processUpdateCommandBlock`, `BlockCommandBlock` (`updateTick`, `execute`, `Mode` and conditional handling), `SPacketUpdateTileEntity`.
Likely: GUI sends wrong mode/auto/conditional flags, server ignores packet because of op/creative check, command executed with the wrong sender or world, redstone power checks failing, output text not sent back to the client.

**A9. Notification bugs.**
Where: toast and notification systems: `GuiToast` / `IToast` (`SystemToast`, `RecipeToast`, `AdvancementToast`), any Eaglercraft-specific notification/badge manager (grep `Notification`, `Badge`), and where they are ticked and drawn from `GuiIngame` / `GuiScreen`.
Likely: queue never cleared or duplicates re-queued, time measured with a clock that jumps, GL state not restored after drawing (breaking other rendering), badge not cleared when the target screen opens, notifications shown while a GUI is open or after disconnect.

**A10. Book and quill broken.**
Where: `GuiScreenBook` (editing, page change, sign flow, `sendBookToServer`), `ItemWritableBook`, `ItemWrittenBook`, `CPacketCustomPayload` channels `MC|BEdit` and `MC|BSign`, `NetHandlerPlayServer.processCustomPayload` (book branches), `ItemWritableBook.isNBTValid`, clipboard code (`GuiScreen.getClipboardString` / `setClipboardString` via the Eagler runtime), text width and line wrapping (`FontRenderer.listFormattedStringToWidth`).
Likely: payload channel mismatch or buffer written with wrong order/length, pages not marked dirty, paste not working, sign step not replacing the item, page limits (max 50 pages, 256 chars per page) enforced wrongly, title length or `resolved` / `generation` tags missing.

**A11. Debug worlds not loading.**
Where: `WorldType.DEBUG_ALL_BLOCK_STATES`, `WorldType.parseWorldType`, `ChunkGeneratorDebug` (static `ALL_VALID_STATES` built from `Block.REGISTRY`), `WorldProviderDebug` / `DimensionType`, `GuiCreateWorld` world type button, `WorldInfo` generator name read/write, `GuiWorldSelection` loading path, `DebugGeneratorSettings`.
Likely: static initialiser running before block registration (empty or null list), world type name lookup failing, `WorldType.getWorldTypeID` mismatch, debug flag lost on save/load, or `Bootstrap` not complete on the worker thread when the chunk generator class initialises.

**A12. Importing worlds crashes.**
Where: world import code path (EPK or zip import, `WorldsDB`, `EaglerSaveFormat`, `SingleplayerServerController.importWorld`, `EPKDecompiler`, `ZipInputStream` handling, `level.dat` read, folder/name sanitising).
Likely: missing or corrupt `level.dat` or region data not handled, null name or duplicate folder name, entries with unusual path separators or directory entries, reading an entire archive into memory, exceptions in the worker causing an unhandled crash instead of an error screen. Fix by validating inputs and surfacing a proper error GUI message rather than crashing.

**A13. Bootstrap initialisation order and crash.**
Where: `Bootstrap.register()` and every place it is called (client main, integrated-server worker, desktop runtime, WASM GC and JS entry points, `EagRuntime.create` and related start-up code).
Check: the call order must match vanilla 1.12.2 `Bootstrap.register()` (sounds, blocks, fire, potions, enchantments, items, potion types, potion helper, entity list, stats, dispenser behaviours, and the loot/advancement/command registries). Registries must be complete before anything reads them. Look for static initialisers that touch `Blocks.*`, `Items.*`, `SoundEvents.*`, `MobEffects.*` or `Enchantments.*` before registration (these produce null or "Accessed ... before bootstrap" exceptions), a double call to `register()`, and a worker thread starting game code before the client finished bootstrap. TeaVM initialises classes lazily and in a different order than the JVM, so do not rely on JVM class-init ordering.

**A14. Possible TPS problems.**
Where: the integrated server main loop (`MinecraftServer.run` / the Eagler worker tick loop), tick timing and catch-up (`currentTime`, `lastTick`, "Can't keep up!" handling), sleeping/yielding between ticks, `tickTimeArray`, per-tick work that scales badly (chunk loading, entity lists, saving).
Likely: sleeping too long or not at all (busy loop), catch-up allowing unbounded ticks, timers using a clock with the wrong unit (ms vs ns), saving or chunk unloading doing too much work in one tick, IPC packet processing blocking the tick. Make the loop keep 20 TPS under normal load and degrade gracefully.

**A15. Chunk read counter on the TPS stats is wrong.**
Where: the TPS/stats screen or overlay (grep `TPS`, `chunkReads`, `chunksRead`, `tickTime`) and the server-to-client IPC stats packet; where the counter is incremented (chunk load path in `ChunkProviderServer` / the chunk loader), reset, and serialised.
Likely: incremented on the wrong event (every `getChunk` instead of disk reads), never reset per interval, reset before being sent, integer overflow or wrong type in the packet, client dividing by the wrong interval.

**A16. Master volume slider broken.**
Where: `GameSettings` (`setSoundLevel`, `getSoundLevel`, `SoundCategory.MASTER`), `SoundHandler.setSoundLevel`, `SoundManager` (`setSoundCategoryVolume`, `getClampedVolume`, `playSound`, `updateAllSounds`), the Eagler audio platform wrapper (`PlatformAudio` / `EaglercraftAudio` and its master gain), music tracker (`MusicTicker`), options GUIs (`GuiScreenOptionsSounds`, `GuiOptionSlider`, `GuiSlider`).
Likely: MASTER changes not applied to sounds already playing, master not multiplied into `getClampedVolume`, music or records/streaming sounds not using the master volume, slider value not saved or reset when the options screen reopens, and `SoundCategory.MASTER` slider not calling the update path that the other categories call.

### Group B - Rendering

**B1. Water flow direction wrong.**
Where: `BlockFluidRenderer.renderFluid`, `BlockLiquid.getSlopeAngle` and flow-vector code (`getFlowVector`), uv selection of still vs flowing sprite, the `atan2` and `sin`/`cos` use (`MathHelper.sin` table).
Likely: sign error or missing `-PI/2` offset, swapped x and z, UV rotation applied on the wrong axis, using the still sprite where flowing is needed, or negative zero / NaN from the slope calculation on flat water.

**B2. Rendering broken with some player skulls.**
Where: `TileEntitySkullRenderer`, `TileEntitySkull` (`updatePlayerProfile`, `setPlayerProfile`), `SkinManager` / Eagler skin loading, `ModelHumanoidHead`, `ModelSkeletonHead`, `ItemSkull` stack rendering in `TileEntityItemStackRenderer`.
Likely: skull with an owner profile but no texture property, base64 texture JSON parse errors, `GameProfile` with null id or name, wrong default skin fallback, hat/overlay layer drawn without blending, skull orientation or offset wrong for floor vs wall variants.

**B3. Transparent skins render wrong.**
Where: skin texture upload path (`EaglerSkinTexture`, `ImageBufferDownload`, `SkinManager`, `AbstractClientPlayer`, `LayerCustomHead`/`LayerArmorBase` overlays), `ModelPlayer` second layers (jacket, sleeves, pants, hat), `GlStateManager.enableBlend` / alpha state around them.
Likely: alpha channel dropped or forced to 255 during conversion, 64x32 legacy skin processing (`setAreaOpaque`/`setAreaTransparent`) applied to 64x64 skins or vice versa, pixel byte order (RGBA vs ARGB), premultiplied alpha, blending disabled while drawing the overlay layer.

**B4. Texture corruption bug.**
Where: `TextureUtil` (`uploadTexture`, `uploadTextureMipmap`, `allocateTexture`), `TextureMap` (`updateAnimations`, `loadTextureAtlas`), `DynamicTexture`, `TextureManager` (`loadTexture`, `deleteTexture`), `GlStateManager.bindTexture` and its bound-texture cache, `EaglercraftGPU` texture id allocation, pixel-store alignment.
Likely: stale bound-texture cache after `deleteTexture` (texture ids reused), upload with wrong width/height/stride, `GL_UNPACK_ALIGNMENT` not 1 for odd widths, animated sprite frames uploaded to the wrong atlas offset, race between resource reload and rendering.

**B5. Some transparent items/blocks render wrong.**
Where: `BlockRenderLayer` assignment (`Block.getBlockLayer` overrides for glass, stained glass, ice, slime, leaves, vines, portals, etc.), `RenderGlobal.renderBlockLayer`, `ChunkRenderDispatcher` / `RenderChunk` layer buffers, `RenderItem` (`renderModel`, `renderItemModelIntoGUI`, alpha func), `GlStateManager.alphaFunc` thresholds, depth mask on translucent pass.
Likely: layer mismatch against vanilla, translucent geometry drawn in the cutout pass or vice versa, depth writes left on, blend function not reset, items in the GUI vs in the world using different alpha handling, sort order of translucent faces.

**B6. Banner colors wrong.**
Where: `TileEntityBannerRenderer`, `BannerTextures` / `TimedBannerTexture`, `LayeredColorMaskTexture` (combines pattern masks with dye colors), `EnumDyeColor` (`getColorComponentValues`, `getColorValue`), `ItemBanner`, banner on shields (`TileEntityItemStackRenderer`).
Likely: channel order wrong (ARGB vs ABGR) in the mask combine step, dye colors taken from the wrong enum accessor (vanilla uses `EnumDyeColor.getColorComponentValues`), colour multiply using signed bytes (missing `& 0xFF`), cache keyed without the pattern list.

**B7. Elytra textures wrong.**
Where: `LayerElytra`, `ModelElytra`, `AbstractClientPlayer` (`getLocationElytra`, `hasElytraTexture`/`isPlayerInfoSet`), `NetworkPlayerInfo`, skin/cape code in the Eagler skin system, `ItemElytra` rendering, the enchant glint in `LayerArmorBase.renderEnchantedGlint`.
Likely: elytra texture path not present in the resource pack or EPK, falling back to the wrong cape/skin texture, UV or texture size mismatch with the model, `GlStateManager` state (colour, alpha, blend) leaking from the cape layer into the elytra layer, elytra not drawn for other players.

**B8. Disable mipmapping on WebGL 1 (it crashes).**
Where: `PlatformOpenGL` (version/capability detection, texture parameter calls), `EaglercraftGPU`, `TextureUtil.uploadTextureMipmap` / `allocateTextureImpl`, `GameSettings.mipmapLevels` and its options slider, any use of `glGenerateMipmap`, `GL_TEXTURE_MAX_LEVEL`, `GL_TEXTURE_MIN_LOD`, `GL_TEXTURE_LOD_BIAS`.
Fix: when the runtime context is WebGL 1 / OpenGL ES 2.0 (find how the code detects this, for example a GL version accessor), force mipmap levels to 0 in the upload path and options (clamp the setting, hide or disable the slider), never call `glTexParameteri(GL_TEXTURE_MAX_LEVEL...)` or other ES3-only parameters, and avoid `glGenerateMipmap` on non-power-of-two textures. WebGL 2 and desktop must be unchanged.

### Group C - Client UI and info

**C1. Version number and spacing wrong in client debug info (F3).**
Where: `GuiOverlayDebug` (`call()` / `getDebugInfoLeft`, `getDebugInfoRight`), version constants (grep `EaglercraftVersion`), blank separator lines.
Fix: left column first line shows the correct client name/version string used elsewhere in the project, no stray or doubled spaces, consistent blank line separators between sections, same layout vanilla uses.

**C2. Default relays not showing.** (Skip as `NOT APPLICABLE` if no relay or shared-world code exists.)
Where: `RelayManager`, relay list GUI (`GuiScreenRelay*` or similar), configuration source for default relays (`EagRuntime.getConfiguration()`-style accessor), merging default and user relays on load.
Likely: defaults loaded but not merged into the displayed list, list built before config is available, defaults dropped when the user list is empty or when saved data exists, wrong primary/default flag.

**C3. User-added relays not saving.** (Same skip rule.)
Where: relay storage write path (local storage / virtual filesystem key), `RelayManager.save()` / `load()`, add/remove dialogs, serialisation format.
Likely: save never called after add/edit/remove, serialisation drops entries or the primary marker, load reads a different key than save writes, entries overwritten by defaults on next launch.

**C4. Client sometimes not knowing the world is being shared.** (Skip if no shared-world support.)
Where: worker-to-client IPC for LAN/share state (`IPCPacket` types for opening/closing/status, `SingleplayerServerController` state, `IntegratedServerState`), pause menu and singleplayer GUIs that display share state.
Likely: the state message is sent once and missed (client not yet listening), no status query when the screen opens, state not cleared on close or world exit, race between the worker starting the share and the client UI registering its handler. Fix by having the client request/refresh state on screen open and handling updates idempotently.

### Group D - Vanilla 1.12.2 bugs

**D1. Entities with certain IDs do not load.**
Where: `NetHandlerPlayClient.handleSpawnObject` / `handleSpawnMob` / `handleSpawnPainting` / `handleSpawnExperienceOrb` / `handleSpawnGlobalEntity`, `WorldClient.addEntityToWorld`, `WorldClient.entitiesById` (`IntHashMap` or a replacement), `Entity.nextEntityID`, `EntityList.createEntityByID`, `EntityTrackerEntry` object-type mapping.
Likely: an `IntHashMap` hashing or growth bug (check the implementation and any replacement collection used in `WorldClient`/`World`), entity id collisions or overflow, a spawn branch that returns without registering the entity for some object types, entity ids above or below some range rejected by a check.

**D2. Entity tracking bug.**
Where: `EntityTracker` (`track`, `untrack`, `updateTrackedEntities`, `sendLeashedEntitiesInChunk`), `EntityTrackerEntry` (`updatePlayerEntity`, `updatePlayerEntities`, `isVisibleTo`/`isPlayerWatchingThisChunk`, `removeTrackedPlayerSymmetric`, `sendMetadataToAllAssociatedPlayers`), `PlayerChunkMap.isPlayerWatchingChunk`.
Likely: entities not re-tracked after a player teleports or changes dimension, visibility check using the wrong distance or the wrong chunk map, tracked-player set not cleared on untrack, entity data (metadata, equipment, passengers, attributes) not sent when a player begins tracking.

**D3. Duplicate entity UUIDs.**
Where: `WorldServer.canAddEntity`, `WorldServer.onEntityAdded` / `onEntityRemoved`, `entitiesByUuid`, `unloadedEntityList`, `World.unloadEntities`, `AnvilChunkLoader.readChunkEntity`, `Entity.setUniqueId` / `generateNewUUID`.
Likely: the old copy is still in the uuid map (queued for removal in `unloadedEntityList`) when the same entity is loaded again from a reloaded chunk, causing "Keeping entity ... that already exists" and a lost entity; or two different entities end up with one UUID after cloning or copying (`copyDataFromOld`). Fix removal ordering so a dead or unloading entity does not block re-adding, and regenerate the UUID when two live distinct entities collide.

**D4. Entity lists not updated correctly.**
Where: `World.updateEntities`, `World.removeEntity` / `removeEntityDangerously`, `World.loadedEntityList`, `unloadedEntityList`, `tickableTileEntities`, `Chunk.addEntity` / `removeEntity` / `removeEntityAtIndex`, `Chunk.onUnload`, `entity.addedToChunk`, `chunkCoordX/Y/Z`.
Likely: entities moving between chunks without the chunk entity lists updating, dead entities left in `loadedEntityList` until a later tick, unloaded chunks not removing their entities from world lists, concurrent modification protection (`processingLoadedTiles`) skipping removals.

**D5. Memory leak with player and painting entities.**
Where: `World.playerEntities`, `playerEntitiesInPortals`/portal lists, `WorldServer.entitiesByUuid`, `EntityTracker` tracked/tracking sets, `PlayerChunkMapEntry.players`, `EntityPlayerMP` references in listeners, `EntityHanging` / `EntityPainting` (`updateBoundingBox`, `onBroken`, `onValidSurface`, static caches), `EntityTrackerEntry.trackingPlayers`, event listener lists (`eventListeners`).
Fix: make sure every collection that adds a player or hanging entity has a matching removal on disconnect, death, dimension change and chunk unload, and that no static or long-lived cache holds a `World` or entity reference.

**D6. Dimension change loses some client state.**
Where: `NetHandlerPlayClient.handleRespawn` (creates a new `WorldClient` and `EntityPlayerSP`), `PlayerControllerMP.createPlayer`, `EntityPlayerSP` copy logic (`getDataManager().setEntryValues`, abilities, attributes, `movementInput`, recipe book, stat manager, sneak/sprint state, `serverBrand`, reduced debug info), `Minecraft.setDimensionAndSpawnPlayer`.
Likely: state not carried across the respawn (recipe book, stat manager, input, sprinting, held slot, reduced-debug flag), difficulty/hardcore/gamemode not applied to the new world, render view entity or boss bars/GUI state not reset in a consistent way.

**D7. Player becomes invisible when entering unloaded chunks with an elytra.**
Where: `WorldClient` / `ChunkProviderClient` (`loadChunk`, `unloadChunk`), `Chunk.onLoad` / `onUnload`, `World.updateEntityWithOptionalForce` (the `addedToChunk` logic), `World.unloadEntities`, `RenderManager`/`RenderGlobal` entity render checks, `NetHandlerPlayServer.processPlayer`/`processVehicleMove` chunk checks, `EntityTrackerEntry` visibility when a player moves fast.
Likely: the local or remote player is removed from the chunk's entity list when the chunk unloads or has not loaded yet, then never re-added when the chunk arrives (`addedToChunk` stuck true/false), so it is skipped by rendering and tracking. Ensure entities are re-added to the correct chunk once it exists and that `addedToChunk` is reset when the entity is removed from a chunk.

### Group E - Multiplayer

These are mostly client-side packet and entity-sync issues. Compare each client handler with vanilla 1.12.2 line by line (`NetHandlerPlayClient`, entity classes, renderers, `DataParameter` ids and serializers, `SPacketEntityMetadata`).

**E1. Boats.**
Where: `EntityBoat` (`updateInputs`, `controlBoat`, `setPaddleState`/`getPaddleState`, interpolation fields `boatPitch`, `lerp`/`setPositionAndRotationDirect`), `CPacketSteerBoat`, `NetHandlerPlayServer.processSteerBoat`, `SPacketSetPassengers` handling in `NetHandlerPlayClient.handleSetPassengers`, `SPacketVehicleMove`, `RenderBoat`, `handleSpawnObject` for boats, `EntityPlayerSP.updateRidden` (sends steer and input packets).
Likely: steer packet not sent or sent with wrong paddle flags, passengers not applied, boat position snapping or jitter due to missing interpolation, paddle animation not synced, boat spawn data (yaw, type) wrong.

**E2. TNT.**
Where: `EntityTNTPrimed` (`FUSE` data parameter, `onUpdate`, motion), `NetHandlerPlayClient.handleSpawnObject` (type 50: initial velocity and owner), `SPacketEntityMetadata` for the fuse, `RenderTNTPrimed` (flash timing from fuse), `SPacketExplosion` handling (`handleExplosion`: knockback and block removal client-side).
Likely: spawn velocity ignored, fuse parameter not synced so TNT never flashes or explodes visually, explosion packet knockback not applied, explosion particles/sound missing.

**E3. Polar bears.**
Where: `EntityPolarBear` (`IS_STANDING` data parameter, `clientSideStandAnimation`), `ModelPolarBear`, `RenderPolarBear`, `handleSpawnMob`, `EntityList` registration and spawn egg id.
Likely: data parameter id or serializer mismatch, standing animation not driven client-side, renderer scale or texture path wrong, mob not spawned on the client.

**E4. Horses.**
Where: `AbstractHorse` / `EntityHorse` data parameters (status flags: tame, saddled, bred, eating, rearing, mouth open; horse variant; armor; owner), `LayerHorseArmor`, `LayerSaddle`, `ModelHorse`, `GuiScreenHorseInventory` and `ContainerHorseInventory`, `SPacketOpenWindow` for entities (entity id field), `CPacketEntityAction` (`START_RIDING_JUMP`, `STOP_RIDING_JUMP`, `OPEN_INVENTORY`), `EntityPlayerSP.horseJumpPower` / `horseJumpPowerCounter`, `SPacketSetPassengers`, rearing and eating animation (`SPacketEntityStatus` and `handleStatusUpdate`).
Likely: metadata flags not read client-side, jump bar and jump packets not sent, inventory GUI not opening or slots misplaced, armor/saddle layers not rendering, mounting not applying passengers.

**E5. Llamas.**
Where: `EntityLlama` (`STRENGTH`, `COLOR`, `VARIANT`, chest flag data parameters, `caravanHead`/`caravanTail`, `joinCaravan`), `ModelLlama` (chest rendering), `LayerLlamaDecor` (carpet), `RenderLlama`, `GuiScreenHorseInventory` (chest slots = 3 × strength), `ContainerHorseInventory`, leash handling (`SPacketEntityAttach`), spit (`EntityLlamaSpit` spawn type and renderer).
Likely: data parameter ids mismatched with the server, chest/carpet layers not rendered, inventory GUI sizing wrong, leash/caravan not synced, llama spit not spawning/rendering.

**E6. Shields.**
Where: `ItemShield` (`getItemUseAction` = BLOCK, `getMaxItemUseDuration`, `onItemRightClick`), `EntityLivingBase` (`HAND_STATES` flags 1 and 2, `notifyDataManagerChange`, `setActiveHand`, `updateActiveHand`, `isActiveItemStackBlocking`, `canBlockDamageSource`, `blockUsingShield`), `NetHandlerPlayClient.handleEntityStatus` (statuses 29 shield block sound, 30 shield break), `ItemRenderer.renderItemInFirstPerson` / `LayerHeldItem` (block pose), `TileEntityItemStackRenderer` (shield model and banner), `ModelBiped` arm pose for BLOCK.
Likely: hand-state metadata not driving `activeItemStack` on the client (so other players never appear to block), first-person block pose missing, damage-block sound/status not handled, shield banner pattern not rendered, using the shield not sending the right use packets.

---

## 5. Deliverable

1. All code changes applied in the workspace.
2. Final report table (section 2, Phase 2) plus a short list of items marked `NEEDS RUNTIME TEST`.
3. Do not create extra files other than the report (put it in `FIX_REPORT.md` at the repo root).


# Eaglercraft 1.12
(README ripped from 1.8)

### Java 17 is recommended for compiling to TeaVM

### Java 8 or greater is required for the desktop runtime

**Most Java IDEs will allow you to import this repository as a gradle project for compiling it to JavaScript.**

Java must be added to your PATH!

**To compile the web client:**
1. Run `CompileEPK`
2. Run `CompileJS` (or the `generateJavaScript` gradle task in your IDE)
3. Check the "javascript" folder

**To compile an offline download:**
1. Run `CompileEPK`
2. Run `CompileJS` (or the `generateJavaScript` gradle task in your IDE)
3. Run `MakeOfflineDownload`
4. Check the "javascript" folder

**To use the desktop runtime:**
1. Open a terminal and run `./gradlew runclient`
2. Run/Debug the client with the included "eaglercraftDebugRuntime" configuration

**To setup a multiplayer server:**

Dead simple test server: https://github.com/catfoolyou/EagsTestServer

To make a server for Eaglercraft 1.12 the recommended software to use is EaglercraftXBungee ("EaglerXBungee") which is included [here](https://github.com/lax1dude/eagl3rxbungee/blob/main/EaglerXBungee-Latest.jar). This is a plugin designed to be used with BungeeCord to allow Eaglercraft players to join your BungeeCord server. It is assumed that the reader already knows what BungeeCord is and has a working server set up that is joinable via java edition. If you don't know what BungeeCord is, please research the topic yourself first before continuing. Waterfall and FlameCord have also been tested, but EaglerXBungee was natively compiled against BungeeCord.

There is an experimental velocity plugin available [here](https://github.com/lax1dude/eagl3rxbungee/blob/main/EaglerXVelocity-Latest.jar) but it is still in development and not recommended for public servers, so be sure to check for updates regularly if you use it. Configuration files are basically identical to EaglercraftXBungee so its safe to just directy copy in your old EaglercraftXBungee config files to the `plugins/eaglerxvelocity` folder and they should work with a minimal number of edits if you are migrating your network from BungeeCord to Velocity.

**Warning:** Both EaglerXBungee and EaglerXVelocity perform a lot of reflection that will inevitably break after a while when BungeeCord or Velocity is updated upstream. Both plugins will display the precise build number of BungeeCord and Velocity that has been tested by the developers and known to be compatible with EaglerXBungee and EaglerXVelocity when the proxy first starts up. If you are experiencing issues, try checking the BungeeCord or Velocity website for old versions and find the closest version number to whatever the current compatible version number is that is printed by EaglerXBungee/EaglerXVelocity, it will probably fix whatever missing functions the error messages are complaining about.

### Installation

Obtain the latest version of the EaglerXBungee JAR file (it can be downloaded in the 1.8 client from the "Multiplayer" screen) and place it in the "plugins" folder of your BungeeCord server. It's recommended to only join native Minecraft 1.12.2 servers through an EaglerXBungee server but plugins like ProtocolSupport have allowed some people to join newer servers too.

Configuration files and other plugin data will be written in `plugins/EaglercraftXBungee`

For more information about EaglerXBungee/Velocity and how to setup a multiplayer server look at the 1.8 readme [here](https://git.eaglercraft.rip/eaglercraft/eaglercraft-1.8#making-a-server)

**Note:** 
This is eclipse-specific problem, just import it into IntelliJ as a Gradle project (NOT as an Eclipse project!) and it will work fine

If you are trying to use the desktop runtime on Linux, make sure you add the "desktopRuntime" folder to the `LD_LIBRARY_PATH` environment variable of the Java process. This should be done automatically by the Eclipse project's default run configuration, but it might not work properly on every system ~~or when the Eclipse project is imported into IntelliJ.~~

The source codes of EaglercraftXBungee and EaglercraftXVelocity are not included here.
