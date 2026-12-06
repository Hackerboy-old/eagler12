# Small Fixes Report

## 1. Missing language keys — DONE

Added missing direct translation keys to the English language resources. The web resource also received the settings-warning, EPK-export, zoom, biome-blend, and particle-culling keys already present in the desktop resource. The code prefix `[EaglercraftX] ` is now a literal text component rather than a translation lookup.

Added keys:

`Edit Profile`, `Invalid damage property. Please pick in [0, 1, 2]`, `add.settingsWarning.continue`, `add.settingsWarning.dontShowAgainOff`, `add.settingsWarning.dontShowAgainOn`, `add.settingsWarning.message`, `add.settingsWarning.title`, `add.worldExport.confirmButton`, `add.worldExport.confirmMessage`, `add.worldExport.confirmTitle`, `add.worldExport.failed`, `add.worldExport.progress`, `add.worldExport.unknownError`, `add.worldExport.worldBusy`, `addServer.SSLWarn1`, `addServer.SSLWarn2`, `addServer.enableCookies`, `addServer.hideAddr`, `auth.continue`, `auth.required`, `chat.exit`, `command.skull.error.invalid.format`, `command.skull.error.invalid.skin`, `command.skull.feedback`, `command.skull.tip`, `createWorld.seedNote`, `defaultUsernameDetected.changeUsername`, `defaultUsernameDetected.continueAnyway`, `defaultUsernameDetected.doNotShow`, `defaultUsernameDetected.text0`, `defaultUsernameDetected.text1`, `defaultUsernameDetected.text2`, `defaultUsernameDetected.title`, `disconnect.tooManyRequests`, `eaglercraft.splashes.halloween`, `eaglercraft.splashes.newyear`, `eaglercraft.splashes.xmas`, `editCape.addCape`, `editCape.clearCape`, `editCape.playerCape`, `editCape.title`, `editProfile.addSkin`, `editProfile.capes`, `editProfile.clearSkin`, `editProfile.importExport`, `editProfile.playerSkin`, `editProfile.title`, `editProfile.username`, `fallbackWebViewScreen.exitButton`, `fallbackWebViewScreen.openButton`, `fallbackWebViewScreen.pleaseWait`, `fallbackWebViewScreen.text0`, `inspectSessionToken.details.expires`, `inspectSessionToken.details.length`, `inspectSessionToken.details.server`, `inspectSessionToken.title`, `key.zoom`, `lanServer.pleaseWait`, `notifications.clearAll`, `notifications.priority`, `notifications.title`, `options.biomeBlendRadius`, `options.cloudHeight.min`, `options.particleCulling`, `recieveServerInfo.title`, `resourcePack.load.deleting`, `resourcePack.load.loading`, `resourcePack.load.pleaseWait`, `resourcePack.load.refreshing`, `resourcePack.prompt.add`, `resourcePack.prompt.delete`, `resourcePack.prompt.text`, `resourcePack.prompt.title`, `revokeSendingScreen.message.opening`, `revokeSendingScreen.message.sending`, `revokeSendingScreen.title`, `revokeSessionToken.button`, `revokeSessionToken.inspect`, `revokeSessionToken.note.0`, `revokeSessionToken.note.1`, `revokeSessionToken.revoke`, `revokeSessionToken.title`, `selectWorld.backup`, `selectWorld.rename`, `singleplayer.backup.duplicate`, `singleplayer.backup.duplicate.tooltip`, `singleplayer.backup.export`, `singleplayer.backup.recreate`, `singleplayer.backup.title`, `singleplayer.backup.vanilla`, `singleplayer.backup.vanilla.tooltip`, `singleplayer.busy.cancelWarning`, `singleplayer.busy.killTask`, `singleplayer.crashed.checkConsole`, `singleplayer.crashed.continue`, `singleplayer.crashed.singleThreadCont`, `singleplayer.crashed.title`, `singleplayer.create.create`, `singleplayer.create.create.tooltip`, `singleplayer.create.import`, `singleplayer.create.import.tooltip`, `singleplayer.create.title`, `singleplayer.create.vanilla`, `singleplayer.create.vanilla.tooltip`, `singleplayer.failed.title`, `singleplayer.import.continue`, `singleplayer.import.enhancedGameRules`, `singleplayer.import.enterName`, `singleplayer.import.loadSpawnChunks`, `singleplayer.import.reading`, `singleplayer.import.title`, `singleplayer.integratedStartup`, `singleplayer.outdatedLANServerKick`, `singleplayer.ramdiskdetected.continue`, `singleplayer.ramdiskdetected.singleThreadCont`, `singleplayer.ramdiskdetected.text0`, `singleplayer.ramdiskdetected.text1`, `singleplayer.ramdiskdetected.title`, `singleplayer.tpscounter.singleThreadMode`, `stat.entityKill`, `webviewPhishingWaring.continue`, `webviewPhishingWaring.dontShowAgain`, `webviewPhishingWaring.text0`, `webviewPhishingWaring.text1`, `webviewPhishingWaring.text2`, `webviewPhishingWaring.title`.

The static audit found 628 direct literal keys and no missing keys in either English resource.

Files: `javascript/lang/en_us.lang`, `desktopRuntime/resources/assets/minecraft/lang/en_us.lang`, `src/game/java/net/minecraft/server/management/ServerConfigurationManager.java`.

## 2. Select World screen — PARTIAL

Removed the standalone export button. The first row is Play Selected World / Create New World; the second is Rename / Delete / Backup / Cancel. Selection-gated buttons remain disabled until a world is selected, and the world list/icons are unchanged. The existing chooser already connects Create, Import EPK, and Import Vanilla World. Added a backup screen with the existing Re-Create flow and working EPK export.

Duplicate and vanilla export are shown disabled with localized tooltips: this workspace has no completed duplicate operation in the worker, and its vanilla converter is not connected to a client/controller export flow. No new storage or IPC implementation was added.

Files: `src/game/java/net/minecraft/client/gui/GuiWorldSelection.java`, `src/main/java/net/lax1dude/eaglercraft/sp/gui/GuiScreenBackupWorldSelection.java`, both English language resources.

## 3. F3 debug text — DONE

Removed the redundant launched-version fragment from both F3 first-line variants; they now show `Minecraft 1.12.2 (Eaglercraft 1.12 u2)`. Existing vanilla-style section spacing is preserved.

File: `src/game/java/net/minecraft/client/gui/GuiOverlayDebug.java`.

## 4. Close-GUI key — DONE

Escape behavior is unchanged; the base GUI handler also accepts `Keyboard.KEY_GRAVE` (backtick).

File: `src/game/java/net/minecraft/client/gui/GuiScreen.java`.

## Verification and in-game checks

- `bash ./gradlew compileJava` passed after each of the four items.
- `bash ./gradlew compileEaglerJava` passed.
- `wasm_gc_teavm/./gradlew generateWasmGC` passed.
- `git diff --check` passed.
- In-game verification is still needed for the screen layout and navigation, import/export buttons, F3 text, and closing with both Escape and backtick.
