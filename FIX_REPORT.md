# Eaglercraft 1.12.2 Bug-Fix Audit

The audit covers the 41 items in Groups A–E. Group D/E paths were traced through entity lifecycle, tracking, spawn and metadata packets, client handlers, and render/input registrations. No game runtime was available; builds and source-level traces are the verification for this pass.

| Item | Status | Files and methods changed | Finding / verification |
|---|---|---|---|
| A1 | ALREADY OK | — | Lingering potion effect/color handling, area-effect-cloud registration, particles, and spawn paths are present; no unsupported null or empty-effect path was found. |
| A2 | FIXED | `src/game/java/net/minecraft/command/CommandBase.java` — `getItemByText` | Added numeric item-ID fallback after registry lookup while preserving the normal command error for unknown items. Root compilation passed. |
| A3 | FIXED | `src/game/java/net/minecraft/world/gen/ChunkProviderServer.java` — `saveChunkData`, `saveChunks`, `unloadQueuedChunks` | A chunk is marked clean only after a successful save; failed queued-unload saves remain queued for retry, and unloaded chunks are removed from both indexes. Root compilation passed. |
| A4 | FIXED | `src/game/java/net/minecraft/client/gui/GuiListWorldSelection.java` — `refreshList` | Refresh now clears stale entries and selection before repopulating the world list. Root compilation passed. |
| A5 | ALREADY OK | — | Advancement managers, client updates, packets, and toast paths are connected; no supported JSON/packet/UI defect was found. |
| A6 | ALREADY OK | — | Recipe-book packet handling, recipe placement, and server-side helper paths are present; no supported source defect was found. |
| A7 | ALREADY OK | — | Fireball spawn types, renderer registrations, impact/explosion handling, and NBT state paths are present; no supported defect was found. |
| A8 | ALREADY OK | — | Command-block GUI packets reach the server checks and execution logic; no supported mode/output defect was found. |
| A9 | FIXED | `src/main/java/net/lax1dude/eaglercraft/notifications/ServerNotificationManager.java` — `removeNotifFromActiveList`, `removeNotifsFromActiveList` | Removing active notifications now marks their badges read before releasing icon references and resorting, keeping unread counts in sync. Root compilation passed. |
| A10 | ALREADY OK | — | Book edit/sign channels, page validation, clipboard use, and server payload branches are present; no supported source defect was found. |
| A11 | ALREADY OK | — | Debug world type registration and generator selection paths are present; no initialization-order defect was found in the inspected startup path. |
| A12 | FIXED | `src/main/java/net/lax1dude/eaglercraft/sp/server/export/WorldConverterEPK.java` — `importWorld`, `validateFileName`; `src/main/java/net/lax1dude/eaglercraft/sp/server/export/WorldConverterMCA.java` — `importWorld`, `validateFileName` | Imports reject empty input, unsafe archive paths, invalid/missing level metadata, and archives without valid `level.dat`. The EPK completeness check runs after the archive is fully read. Root and wasm-gc builds passed. |
| A13 | ALREADY OK | — | Bootstrap registration is completed before the inspected client/server startup paths consume registries; no duplicate or premature access was found. |
| A14 | FIXED | `src/main/java/net/lax1dude/eaglercraft/sp/server/EaglerMinecraftServer.java` — `mainLoop` | The worker loop sleeps while paused or ahead of schedule, ticks at the 50 ms cadence, and bounds catch-up after delays. Root compilation passed. |
| A15 | FIXED | `src/game/java/net/minecraft/world/gen/ChunkProviderServer.java` — `loadChunkFromFile` | The read counter now increments only when a chunk is actually loaded from the chunk loader, not on cache hits or generation. Root compilation passed. |
| A16 | FIXED | `src/game/java/net/minecraft/client/audio/SoundManager.java` — `getClampedVolume` | The master category is multiplied into effective sound volume, including already-playing sounds updated through the existing volume path. Root compilation passed. |
| B1 | ALREADY OK | — | Fluid flow angle calculation already applies the expected quarter-turn offset and axis mapping. |
| B2 | FIXED | `src/game/java/net/minecraft/client/renderer/tileentity/TileEntitySkullRenderer.java` | Profiles without UUIDs now reach the skin cache’s fallback logic instead of bypassing it. Root compilation passed. |
| B3 | ALREADY OK | — | Skin alpha and legacy-skin processing paths were checked; no dropped-alpha or incorrect legacy conversion was found. |
| B4 | FIXED | `src/main/java/net/lax1dude/eaglercraft/opengl/ImageData.java` — `copyPixelsFrom`, `drawLayer` | Source and destination rows now use their respective image widths rather than the copied region width, fixing offset/stride corruption. Root and wasm-gc builds passed. |
| B5 | ALREADY OK | — | The inspected transparent block layers and render-pass assignments match the intended vanilla layer behavior. |
| B6 | FIXED | `src/game/java/net/minecraft/client/renderer/texture/LayeredColorMaskTexture.java` — `loadTexture` | Pattern-mask alpha is retained when the dye color is composed, rather than deriving output alpha from a color channel. Root compilation passed. |
| B7 | ALREADY OK | — | Elytra texture selection and player fallback paths are present; no incorrect cape/skin fallback was found. |
| B8 | FIXED | `src/game/java/net/minecraft/client/Minecraft.java`; `src/game/java/net/minecraft/client/settings/GameSettings.java`; `src/game/java/net/minecraft/client/gui/GuiVideoSettings.java`; `src/game/java/net/minecraft/client/renderer/texture/TextureMap.java`; `src/game/java/net/minecraft/client/renderer/texture/TextureUtil.java` | GLES 2 forces mip levels to zero, hides the unsupported slider, and avoids ES3-only texture parameters and lower mip uploads. Root and wasm-gc builds passed. |
| C1 | FIXED | `src/game/java/net/minecraft/client/gui/GuiOverlayDebug.java` — debug-info list construction | Both debug-info variants use the project’s client version string and consistent spacing. Root compilation passed. |
| C2 | NOT APPLICABLE | — | Configuration adapters load relay defaults, but this workspace has no relay-list GUI to display them. |
| C3 | NOT APPLICABLE | — | No user-added relay management UI or save path exists in this workspace. |
| C4 | NOT APPLICABLE | — | Shared-world/LAN hosting state is not implemented; the pause-menu option is explicitly unsupported. |
| D1 | ALREADY OK | — | `IntHashMap` retains collision chaining and growth; spawn handlers register supported entities and guard unknown types. |
| D2 | ALREADY OK | — | Tracking entries update player visibility, send spawn/metadata/passenger state, and are removed from player trackers on logout and dimension change. |
| D3 | FIXED | `src/game/java/net/minecraft/world/WorldServer.java` — `canAddEntity` | Stale/dead or unloading UUID entries are removed before accepting a replacement. A collision between two live non-player entities now assigns the incoming entity a fresh UUID instead of silently rejecting it; duplicate-player behavior remains unchanged. Root and wasm-gc builds passed. |
| D4 | ALREADY OK | — | World removal queues, chunk membership, movement between chunk sections, and client spawn-queue re-addition are all handled by the existing lifecycle paths. |
| D5 | ALREADY OK | — | Disconnect and dimension-change paths remove players from world, tracker, chunk-map, UUID, and skin/cape service collections; no hanging-entity cache retains world/entity instances. |
| D6 | ALREADY OK | — | Respawn copies data-manager state, statistics, recipe book, brand, reduced-debug state, movement input, and capabilities to the replacement client player. |
| D7 | ALREADY OK | — | Client chunk unload queues live entities for respawn; entities whose destination chunk is absent clear `addedToChunk` and are re-added when that chunk becomes available. |
| E1 | ALREADY OK | — | Boat input sends paddle state, the server applies steering, passengers are reconciled, and boat position updates use interpolation. |
| E2 | ALREADY OK | — | TNT spawn, fuse metadata, client fuse updates, and explosion knockback/effects are connected. |
| E3 | ALREADY OK | — | Polar-bear type registration, spawn mapping, standing metadata, animation state, and renderer registration are present. |
| E4 | ALREADY OK | — | Horse metadata, jump/open-inventory actions, entity-window ID, passenger updates, and status animations are connected. |
| E5 | ALREADY OK | — | Llama strength/color/variant/chest metadata, inventory sizing, renderer layers, caravan behavior, and spit spawn/render paths are present. |
| E6 | ALREADY OK | — | Hand-state metadata initializes remote active items, shield block/break statuses play sounds, and the first-person BLOCK pose is present. |

## Verification

- `bash ./gradlew compileJava` — passed.
- `wasm_gc_teavm/./gradlew generateWasmGC` — passed.
- Builds report existing Java deprecation/unchecked warnings only.
- The EPK completeness check was re-read after moving it outside the archive iteration; both builds passed with that control flow.
- Group D/E conclusions are source-level traces; no game session or multiplayer server was launched.

## In-game tests still recommended

The following changed behavior still needs direct gameplay confirmation: `/give` by namespaced and numeric ID; block edits surviving save/unload/reload; world-list refresh after import/delete; notification unread counts; integrated-server TPS/pause behavior; malformed and valid EPK/MCA imports; chunk-read counter display; master-volume changes on active sounds; skulls with missing UUIDs; non-square image composition, banner patterns, and transparent textures; mipmapping under WebGL 1; F3 version text; and duplicate-UUID entity loading.

Boat, TNT, polar-bear, horse, llama, and shield synchronization should also be exercised in multiplayer. Their source paths are connected, but static inspection cannot establish runtime behavior across a real client/server session.

## Uncertainty

- No interactive browser or desktop game run was available, so rendering and multiplayer conclusions are not runtime-validated.
- The duplicate-UUID repair chooses a fresh UUID for the incoming live non-player entity, preserving the already registered entity; this avoids dropping the incoming entity while keeping the collision case isolated.
- Relay configuration code exists, but relay display/editing screens and shared-world hosting do not exist in this workspace, so C2–C4 are not applicable rather than broken.
