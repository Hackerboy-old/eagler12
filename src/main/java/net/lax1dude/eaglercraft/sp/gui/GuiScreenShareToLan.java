package net.lax1dude.eaglercraft.sp.gui;

import java.io.IOException;

import net.lax1dude.eaglercraft.sp.SingleplayerServerController;
import net.lax1dude.eaglercraft.sp.lan.LANServerController;
import net.lax1dude.eaglercraft.sp.relay.RelayManager;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.GameType;

public class GuiScreenShareToLan extends GuiScreen {

	private final GuiScreen parent;
	private GuiTextField worldName;
	private GuiButton gameModeButton;
	private GuiButton cheatsButton;
	private GuiButton hiddenButton;
	private GameType gameType = GameType.SURVIVAL;
	private boolean cheats;
	private boolean hidden;

	public GuiScreenShareToLan(GuiScreen parent) {
		this.parent = parent;
	}

	@Override
	public void initGui() {
		buttonList.clear();
		buttonList.add(new GuiButton(0, width / 2 - 100, height - 28, 98, 20,
				I18n.format("lanServer.start")));
		buttonList.add(new GuiButton(1, width / 2 + 2, height - 28, 98, 20,
				I18n.format("gui.cancel")));
		gameModeButton = new GuiButton(2, width / 2 - 100, 120, 98, 20, "");
		cheatsButton = new GuiButton(3, width / 2 + 2, 120, 98, 20, "");
		hiddenButton = new GuiButton(4, width / 2 - 100, 146, 200, 20, "");
		buttonList.add(gameModeButton);
		buttonList.add(cheatsButton);
		buttonList.add(hiddenButton);
		buttonList.add(new GuiButton(5, width / 2 - 100, 172, 200, 20,
				I18n.format("eaglercraft.directConnect.lanWorldRelay")));
		worldName = new GuiTextField(0, fontRendererObj, width / 2 - 100, 82, 200, 20);
		worldName.setMaxStringLength(252);
		worldName.setText(mc.player.getName() + "'s World");
		updateLabels();
	}

	private void updateLabels() {
		gameModeButton.displayString = I18n.format("selectWorld.gameMode") + ": "
				+ I18n.format("selectWorld.gameMode." + gameType.getName());
		cheatsButton.displayString = I18n.format("selectWorld.allowCommands") + ": "
				+ I18n.format(cheats ? "options.on" : "options.off");
		hiddenButton.displayString = I18n.format("eaglercraft.lanServer.hidden") + ": "
				+ I18n.format(hidden ? "options.on" : "options.off");
	}

	@Override
	protected void actionPerformed(GuiButton button) throws IOException {
		if (button.id == 1) {
			mc.displayGuiScreen(parent);
		} else if (button.id == 2) {
			gameType = GameType.getByID((gameType.getID() + 1) % 4);
			updateLabels();
		} else if (button.id == 3) {
			cheats = !cheats;
			updateLabels();
		} else if (button.id == 4) {
			hidden = !hidden;
			updateLabels();
		} else if (button.id == 5) {
			mc.displayGuiScreen(new GuiScreenRelaySettings(this));
		} else if (button.id == 0) {
			if (LANServerController.isLANOpen()) {
				return;
			}
			if (!LANServerController.supported() || !SingleplayerServerController.isWorldReady()) {
				mc.displayGuiScreen(new GuiScreenNoRelays(this, "eaglercraft.noRelay.titleFail"));
				return;
			}
			String name = worldName.getText().trim();
			if (name.isEmpty()) {
				name = mc.player.getName() + "'s World";
			}
			if (name.length() > 252) {
				name = name.substring(0, 252);
			}
			mc.displayGuiScreen(null);
			mc.loadingScreen.eaglerShow(I18n.format("lanServer.pleaseWait"), name);
			String code = LANServerController.shareToLAN(
					relay -> mc.loadingScreen.displayLoadingString("Connecting: " + relay),
					name, hidden);
			if (code == null) {
				mc.displayGuiScreen(new GuiScreenNoRelays(this,
						RelayManager.relayManager.count() == 0 ? "eaglercraft.noRelay.title"
								: "eaglercraft.noRelay.titleFail"));
				return;
			}
			SingleplayerServerController.configureLAN(gameType.getID(), cheats,
					LANServerController.currentICEServers);
			String message = I18n.format("eaglercraft.lanServer.opened")
					.replace("$relay$", LANServerController.getCurrentURI()).replace("$code$", code);
			mc.ingameGUI.getChatGUI().printChatMessage(new TextComponentString(message));
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (worldName.textboxKeyTyped(typedChar, keyCode)) {
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		worldName.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	public void updateScreen() {
		worldName.updateCursorCounter();
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawDefaultBackground();
		drawCenteredString(fontRendererObj, I18n.format("lanServer.title"), width / 2, 34, 0xFFFFFF);
		drawCenteredString(fontRendererObj, I18n.format("eaglercraft.lanServer.worldName"), width / 2, 60, 0xFFFFFF);
		worldName.drawTextBox();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
