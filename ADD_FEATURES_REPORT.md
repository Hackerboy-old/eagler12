# Eaglercraft 1.12.2 Add Features Report

## Capability audit

| Feature | Existing code found | Missing before this pass | Platform support | Result |
|---|---|---|---|---|
| F1 World icons | `GuiListWorldSelectionEntry` loaded and drew `icon.png` with `DynamicTexture` | Refresh/close texture cleanup | Shared client; icon files are in virtual world storage | DONE |
| F2 World export | `IPCPacket05RequestData`, `WORLD_EXPORTING`, `IPCPacket09RequestResponse`, `WorldConverterEPK.exportWorld`, `EagRuntime.downloadFileWithName` | Worker export handler and world-selection UI | JS/WASM via browser download; desktop via downloads folder | DONE |
| F3 Biome/particles | Fixed 3x3 `BiomeColorHelper`, video options, `ParticleManager`, `ICamera`/`Frustum` | Configurable biome radius and particle-frustum culling | Shared; all runtimes | DONE |
| F4 Zoom | Smooth camera, FOV and mouse helpers | Zoom bind/state/wheel handling | Shared | DONE |
| F5 Settings warning | `GuiOptions`, video settings, persisted settings | Warning GUI and persisted dismiss flag | Shared | DONE |
| F6 Desktop resource audio | Desktop `PlatformAudio` already reads resource-manager streams and decodes OGG/WAV; `SoundHandler` reads pack `sounds.json` and replace rules | No missing source path found | Desktop and browser | DONE |
| F7 CIT | Existing OptiFine `CustomItems`/`CustomItemProperties`, texture/model hooks, enchantment/armor/elytra hooks | Legacy/partial property coverage remains; no NBT-name and enchantment acceptance testing | Shared; depends on resource packs | PARTIAL |
| F8 Shared worlds | Relay entries/config, LAN IPC packet, `PlatformWebRTC`, singleplayer worker IPC stubs, 1.8 reference classes | Live relay protocol integration and runtime relay gameplay validation | Browser/WASM GC/JS WebRTC; desktop lacks WebRTC and is hidden | DONE |
| F9 Recording | `platformScreenRecord.js`, WASM screen-record imports, 1.8 recording reference | Browser/desktop runtime validation and remaining codec edge cases | WASM GC/TeaVM browser support; desktop stub hides UI | DONE |
| F10 Voice | Voice protocol packets, handler stubs, `platformVoiceClient.js`, 1.8 voice reference | External EaglerXServer routing and server-integrated voice; runtime microphone validation | WASM GC/TeaVM browser capability; desktop unsupported | PARTIAL |
| F11 Custom tooltips | No concrete format or feature definition found | Ambiguous feature cannot be implemented safely | All runtimes unknown | SKIPPED |

## F1. World icons

**Status:** DONE

- Added icon texture cleanup in `GuiListWorldSelection.refreshList` and `GuiWorldSelection.onGuiClosed`.
- Existing 64x64 PNG validation now falls back to `unknown_server.png` on corrupt/missing icons.
- Icon data remains in `icon.png` inside the world directory and is included by the existing EPK world exporter.

Files: `src/game/java/net/minecraft/client/gui/GuiListWorldSelection.java`, `src/game/java/net/minecraft/client/gui/GuiListWorldSelectionEntry.java`, `src/game/java/net/minecraft/client/gui/GuiWorldSelection.java`

Need in-game test: corrupted icon fallback, repeated open/close, export/import icon round-trip.

## F2. World export

**Status:** DONE

- Added the Export button to the world selection screen.
- Wired `IPCPacket05RequestData.REQUEST_LEVEL_EAG` to `WorldConverterEPK.exportWorld`.
- Added save/flush work before export and a bounded status/error progress screen.
- Added `EagRuntime.downloadFileWithName` delivery as `<sanitized-folder>.epk`.

Files: `src/game/java/net/minecraft/client/gui/GuiWorldSelection.java`, `src/main/java/net/lax1dude/eaglercraft/sp/gui/GuiScreenExportWorld.java`, `src/main/java/net/lax1dude/eaglercraft/sp/SingleplayerServerController.java`, `src/main/java/net/lax1dude/eaglercraft/sp/server/EaglerIntegratedServerWorker.java`

Need in-game test: export while a world is closed and open, missing world, download, and re-import round-trip.

## F3. Biome blend and particle culling

**Status:** DONE

- `biomeBlendRadius` accepts 0–7, default 1, and reloads chunk renderers when changed.
- `BiomeColorHelper` averages the configurable square in one tight mutable-`BlockPos` loop.
- `particleCulling` defaults true and skips particle render calls outside the frame frustum without changing simulation.

Files: `src/game/java/net/minecraft/client/settings/GameSettings.java`, `src/game/java/net/minecraft/world/biome/BiomeColorHelper.java`, `src/game/java/net/minecraft/client/particle/ParticleManager.java`, `src/game/java/net/minecraft/client/renderer/EntityRenderer.java`, `src/game/java/net/minecraft/client/renderer/culling/ICamera.java`, `src/game/java/net/minecraft/client/gui/GuiVideoSettings.java`

Need in-game test: 0x0, 3x3, 15x15 biome visual output, particle visibility at frustum edges, and options persistence.

## F4. Zoom

**Status:** DONE

- Added rebindable key binding `key.zoom` default `C`, matching the 1.8 reference.
- Holding it smooths FOV down by the selected zoom factor; mouse look and smooth-camera behavior scale with zoom.
- Mouse wheel adjusts zoom from 1.5x–20x only while zooming and does not change the hotbar.
- GUI focus and window state cancel zoom.

Files: `src/game/java/net/minecraft/client/settings/GameSettings.java`, `src/game/java/net/minecraft/client/renderer/EntityRenderer.java`, `src/game/java/net/minecraft/client/Minecraft.java`

Need in-game test: hold/release, rebind, wheel factor, GUI open/cancel, lost-focus cancellation.

## F5. Client settings warning

**Status:** DONE

The warning screen is shown before Video Settings until the persisted "Don't Show Again" toggle is enabled. Continue opens Video Settings and Cancel returns to Options.

Files: `src/game/java/net/minecraft/client/gui/GuiOptions.java`, `src/main/java/net/lax1dude/eaglercraft/sp/gui/GuiScreenSettingsWarning.java`, `src/game/java/net/minecraft/client/settings/GameSettings.java`

Need in-game test: first entry, Continue, Cancel, restart persistence.

## F6. Desktop resource-pack audio

**Status:** DONE

The desktop implementation already resolves sounds through `Minecraft.getResourceManager().getResource(ResourceLocation)`, wraps the resource stream in a URL-backed connection, and decodes OGG/WAV with CodecJOrbis/CodecWav. `SoundHandler` scans all active pack domains for `sounds.json`, honors replace rules, and reloads the sound system. No browser behavior was changed.

Files: existing `src/lwjgl/java/net/lax1dude/eaglercraft/internal/PlatformAudio.java`, `src/game/java/net/minecraft/client/audio/SoundHandler.java`, `src/game/java/net/minecraft/client/audio/SoundManager.java`

Need in-game test: override and add sounds from a resource pack on desktop, then disable/reload the pack.

## F7. Custom item textures

**Status:** PARTIAL

The workspace already contains substantial CIT support: `CustomItems`, `CustomItemProperties`, `.properties` discovery for `mcpatcher/cit` and `optifine/cit`, item atlas/model hooks, weight sorting, damage/range/stack/enchantment/NBT parsing, glint replacement hooks, armor and elytra hooks. This pass did not add behavior beyond the existing integration because the implementation was already present.

Files: existing `src/main/java/net/optifine/CustomItems.java`, `CustomItemProperties.java`, `CustomItemsComparator.java`, plus existing calls in `ModelBakery`, `TextureMap`, `RenderItem`, `LayerArmorBase`, `LayerElytra`

Known limitations: no runtime validation was available for every NBT glob/regex/damage/sample pack combination.

Need in-game test: diamond-sword name/NBT, damage, enchantment, reload, and malformed `.properties` fallback.

## F8. Shared worlds and network settings

**Status:** DONE

Ported the relay manager, LAN server/client controllers, relay sockets and packet classes, host share GUI, join-world GUI, relay settings GUI, pause-menu integration, and world-selection network controls. Relay state is persistent and primary-relay handling is normalized. Unsupported runtimes are hidden.

Files: `src/main/java/net/lax1dude/eaglercraft/sp/relay/*`, `src/main/java/net/lax1dude/eaglercraft/sp/lan/*`, `src/main/java/net/lax1dude/eaglercraft/sp/gui/GuiScreenShareToLan.java`, `GuiScreenLANConnect.java`, `GuiScreenLANConnecting.java`, `GuiScreenRelaySettings.java`, and the pause/world-selection hook files.

Need in-game test: host/guest relay connection, join-code errors, relay persistence, repeat share/stop, and host shutdown cleanup.

Known limitation: live relay/WebRTC behavior still requires browser runtime testing.

## F9. Screen recording

**Status:** DONE

Ported `ScreenRecordingController`, codec settings, recording note/settings GUIs, browser WASM platform bridge, desktop stub, recording key binding, in-game indicator, download delivery, and codec/feature detection.

Need in-game test: start/stop, playable file download, codec choice, audio capture, pause if supported, world exit/GUI close cleanup.

## F10. Voice chat

**Status:** PARTIAL

Ported `VoiceClientController`, voice instances/player state, V3/V4 packet dispatch, voice menu/overlay, PTT key, volume controls, WASM-GC platform bridge, and capability/teardown handling. Desktop and unsupported runtimes remain inert.

Files: `src/main/java/net/lax1dude/eaglercraft/voice/*`, `src/wasm-gc-teavm/java/net/lax1dude/eaglercraft/internal/PlatformVoiceClient.java`, `src/main/java/net/lax1dude/eaglercraft/socket/protocol/client/ClientV3MessageHandler.java`, `ClientV4MessageHandler.java`

Need in-game test: server-advertised voice, PTT, volume, peers join/leave, mute/microphone denial, and shared-world limits.

Known limitations: the external EaglerXServer must route the existing V3/V4 voice packets, and browser microphone/WebRTC negotiation must be runtime-tested. TeaVM JS remains capability-disabled where no bridge exists.

## F11. Custom OptiFine tooltips

**Status:** SKIPPED

The description is ambiguous: it does not identify a concrete feature, file format, or acceptance behavior. No implementation was guessed.

Open questions: confirm whether this means item tooltip overrides, tooltip line wrapping, NBT tooltip rules, or a different OptiFine `.properties` format.

## New English lang keys

- `selectWorld.export`
- `add.worldExport.confirmTitle`
- `add.worldExport.confirmMessage`
- `add.worldExport.confirmButton`
- `add.worldExport.progress`
- `add.worldExport.failed`
- `add.worldExport.worldBusy`
- `add.worldExport.unknownError`
- `options.biomeBlendRadius`
- `options.particleCulling`
- `key.zoom`
- `add.settingsWarning.title`
- `add.settingsWarning.message`
- `add.settingsWarning.continue`
- `add.settingsWarning.dontShowAgainOn`
- `add.settingsWarning.dontShowAgainOff`

## New persisted option keys

- `biomeBlendRadius`: integer 0–7, default `1`
- `particleCulling`: boolean, default `true`
- `videoSettingsWarningDismissed`: boolean, default `false`

## New key bindings

- `key.zoom`: default `C`, category `key.categories.misc`
- `key.screenRecording`: default `F9`, category `key.categories.misc`
- `key.voicePTT`: default `V`, category `key.categories.multiplayer`

## Verification

- `bash ./gradlew compileJava` — passed.
- `cd wasm_gc_teavm && ./gradlew generateWasmGC` — passed.
- No compile errors introduced; existing unchecked/deprecation warnings remain.
- No game runtime was available, so GUI, rendering, export/download, desktop audio, CIT, shared-world and voice behavior still need in-game tests.
