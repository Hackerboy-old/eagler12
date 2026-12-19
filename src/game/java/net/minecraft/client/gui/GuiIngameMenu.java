package net.minecraft.client.gui;

import java.io.IOException;
import net.lax1dude.eaglercraft.internal.buffer.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.PauseMenuCustomizeState;
import net.lax1dude.eaglercraft.minecraft.GuiButtonWithStupidIcons;
import net.lax1dude.eaglercraft.notifications.GuiButtonNotifBell;
import net.lax1dude.eaglercraft.notifications.GuiScreenNotifications;
import net.lax1dude.eaglercraft.opengl.GlStateManager;
import net.lax1dude.eaglercraft.sp.SingleplayerServerController;
import net.lax1dude.eaglercraft.sp.lan.LANServerController;
import net.lax1dude.eaglercraft.sp.gui.GuiScreenShareToLan;
import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.Mouse;
import net.lax1dude.eaglercraft.webview.GuiScreenPhishingWarning;
import net.lax1dude.eaglercraft.webview.GuiScreenRecieveServerInfo;
import net.lax1dude.eaglercraft.webview.GuiScreenServerInfo;
import net.lax1dude.eaglercraft.voice.GuiVoiceMenu;
import net.minecraft.client.gui.achievement.GuiStats;
import net.minecraft.client.gui.advancements.GuiScreenAdvancements;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.I18n;

public class GuiIngameMenu extends GuiScreen implements GuiYesNoCallback {

	boolean hasSentAutoSave = !SingleplayerServerController.isWorldRunning();

	private GuiButtonNotifBell notifBellButton;
	private GuiButton lanButtonRef;

	// TEMPORARY: memory stress test buttons (remove once the memory crash is sorted out)
	private static final List<ByteBuffer> tempHeldBuffers = new ArrayList<ByteBuffer>();
	private static final int TEMP_CHUNK_MB = 64;
	private GuiVoiceMenu voiceMenu;

	public GuiIngameMenu() {
		if (EagRuntime.getConfiguration().isAllowVoiceClient()) {
			voiceMenu = new GuiVoiceMenu(this);
		}
	}

	private boolean voiceMenuActive() {
		return voiceMenu != null && (!mc.isSingleplayer() || LANServerController.isHostingLAN());
	}
	
	/**
	 * Adds the buttons (and other controls) to the screen in question. Called when
	 * the GUI is displayed and when the window resizes, the buttonList is cleared
	 * beforehand.
	 */
	public void initGui() {
		this.buttonList.clear();
		int i = -16;
		int j = 98;
		this.buttonList.add(new GuiButtonWithStupidIcons(1, this.width / 2 - 100, this.height / 4 + 120 + -16, I18n.format("menu.returnToMenu"), PauseMenuCustomizeState.icon_disconnect_L,
				PauseMenuCustomizeState.icon_disconnect_L_aspect, PauseMenuCustomizeState.icon_disconnect_R,
				PauseMenuCustomizeState.icon_disconnect_R_aspect));

		if (!this.mc.isIntegratedServerRunning()) {
			(this.buttonList.get(0)).displayString = I18n.format("menu.disconnect");
			if (this.mc.player != null && this.mc.player.connection.getEaglerMessageProtocol().ver >= 4) {
				this.buttonList.add(notifBellButton = new GuiButtonNotifBell(11, width - 22, height - 22));
				notifBellButton.setUnread(mc.player.connection.getNotifManager().getUnread());
			}
		}

		this.buttonList.add(new GuiButtonWithStupidIcons(4, this.width / 2 - 100, this.height / 4 + 24 + -16, I18n.format("menu.returnToGame"), PauseMenuCustomizeState.icon_backToGame_L,
				PauseMenuCustomizeState.icon_backToGame_L_aspect, PauseMenuCustomizeState.icon_backToGame_R,
				PauseMenuCustomizeState.icon_backToGame_R_aspect));
		
		this.buttonList.add(new GuiButtonWithStupidIcons(0, this.width / 2 - 100, this.height / 4 + 96 + -16, 98, 20,
				I18n.format("menu.options"), PauseMenuCustomizeState.icon_options_L,
				PauseMenuCustomizeState.icon_options_L_aspect, PauseMenuCustomizeState.icon_options_R,
				PauseMenuCustomizeState.icon_options_R_aspect));
		
		GuiButton lanButton = null;
		if (LANServerController.supported() && this.mc.isIntegratedServerRunning()) {
			lanButton = this.addButton(new GuiButtonWithStupidIcons(7, this.width / 2 + 2,
					this.height / 4 + 96 + -16, 98, 20, I18n.format("menu.shareToLan"),
					PauseMenuCustomizeState.icon_discord_L, PauseMenuCustomizeState.icon_discord_L_aspect,
					PauseMenuCustomizeState.icon_discord_R, PauseMenuCustomizeState.icon_discord_R_aspect));
			lanButtonRef = lanButton;
			if (LANServerController.isLANOpen()) {
				lanButton.displayString = I18n.format("eaglercraft.menu.closeLan");
			}
		}
		
		this.buttonList.add(new GuiButtonWithStupidIcons(5, this.width / 2 - 100, this.height / 4 + 48 + -16, 98, 20,
				I18n.format("gui.advancements"), PauseMenuCustomizeState.icon_achievements_L,
				PauseMenuCustomizeState.icon_achievements_L_aspect, PauseMenuCustomizeState.icon_achievements_R,
				PauseMenuCustomizeState.icon_achievements_R_aspect));
		
		this.buttonList.add(
				new GuiButtonWithStupidIcons(6, this.width / 2 + 2, this.height / 4 + 48 + -16, 98, 20, I18n.format("gui.stats"), PauseMenuCustomizeState.icon_statistics_L,
						PauseMenuCustomizeState.icon_statistics_L_aspect, PauseMenuCustomizeState.icon_statistics_R,
						PauseMenuCustomizeState.icon_statistics_R_aspect));
		
		if (PauseMenuCustomizeState.discordButtonMode != PauseMenuCustomizeState.DISCORD_MODE_NONE) {
			if (lanButton == null) {
				lanButton = this.addButton(new GuiButtonWithStupidIcons(8, this.width / 2 + 2,
						this.height / 4 + 96 - 16, 98, 20, "" + PauseMenuCustomizeState.discordButtonText,
						PauseMenuCustomizeState.icon_discord_L, PauseMenuCustomizeState.icon_discord_L_aspect,
						PauseMenuCustomizeState.icon_discord_R, PauseMenuCustomizeState.icon_discord_R_aspect));
			} else {
				lanButton.id = 8;
				lanButton.displayString = "" + PauseMenuCustomizeState.discordButtonText;
			}
		}
		
		// TEMPORARY: sits next to Options (or next to the LAN/Discord button when that one is shown)
		{
			int tempX = (lanButton == null) ? this.width / 2 + 2 : this.width / 2 + 104;
			int tempY = this.height / 4 + 96 - 16;
			this.buttonList.add(new GuiButton(98, tempX, tempY, 62, 20, "+" + TEMP_CHUNK_MB + "MB"));
			this.buttonList.add(new GuiButton(99, tempX + 64, tempY, 34, 20, "Free"));
		}

		if (PauseMenuCustomizeState.serverInfoMode != PauseMenuCustomizeState.DISCORD_MODE_NONE) {
			this.buttonList.add(new GuiButtonWithStupidIcons(9, this.width / 2 - 100, this.height / 4 + 72 - 16,
					PauseMenuCustomizeState.serverInfoButtonText, PauseMenuCustomizeState.icon_serverInfo_L,
					PauseMenuCustomizeState.icon_serverInfo_L_aspect, PauseMenuCustomizeState.icon_serverInfo_R,
					PauseMenuCustomizeState.icon_serverInfo_R_aspect));
		}

		if (!hasSentAutoSave) {
			hasSentAutoSave = true;
			SingleplayerServerController.autoSave();
		}
	}

	/**
	 * Called by the controls from the buttonList when activated. (Mouse pressed for
	 * buttons)
	 */
	protected void actionPerformed(GuiButton button) throws IOException {
		switch (button.id) {
		case 0:
			this.mc.displayGuiScreen(new GuiOptions(this, this.mc.gameSettings));
			break;

		case 1:
			boolean flag = this.mc.isIntegratedServerRunning();
			button.enabled = false;
			this.mc.world.sendQuittingDisconnectingPacket();
			this.mc.loadWorld((WorldClient) null);

			if (flag) {
				this.mc.shutdownIntegratedServer(new GuiMainMenu());
			} else {
				this.mc.shutdownIntegratedServer(new GuiMultiplayer(new GuiMainMenu()));
			}

		case 2:
		case 3:
		default:
			break;

		case 4:
			this.mc.displayGuiScreen((GuiScreen) null);
			this.mc.setIngameFocus();
			break;

		case 5:
			this.mc.displayGuiScreen(new GuiScreenAdvancements(this.mc.player.connection.func_191982_f()));
			break;

		case 6:
			this.mc.displayGuiScreen(new GuiStats(this, this.mc.player.getStatFileWriter()));
			break;
		case 7:
			if (LANServerController.isLANOpen()) {
				if (LANServerController.hasPeers()) {
					this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("eaglercraft.lanServer.wouldYouLikeToKick"),
							"", I18n.format("gui.yes"), I18n.format("gui.no"), 0));
				} else {
					this.confirmClicked(false, 0);
				}
			} else {
				this.mc.displayGuiScreen(new GuiScreenShareToLan(this));
			}
			break;
		case 8:
			if (PauseMenuCustomizeState.discordButtonMode == PauseMenuCustomizeState.DISCORD_MODE_INVITE_URL
					&& PauseMenuCustomizeState.discordInviteURL != null) {
				EagRuntime.openLink(PauseMenuCustomizeState.discordInviteURL);
			}
			break;
		case 9:
			switch (PauseMenuCustomizeState.serverInfoMode) {
			case PauseMenuCustomizeState.SERVER_INFO_MODE_EXTERNAL_URL:
				if (PauseMenuCustomizeState.serverInfoURL != null) {
					EagRuntime.openLink(PauseMenuCustomizeState.serverInfoURL);
				}
				break;
			case PauseMenuCustomizeState.SERVER_INFO_MODE_SHOW_EMBED_OVER_HTTP:
				if (PauseMenuCustomizeState.serverInfoURL != null) {
					GuiScreen screen = GuiScreenServerInfo.createForCurrentState(this,
							PauseMenuCustomizeState.serverInfoURL);
					if (!this.mc.gameSettings.hasHiddenPhishWarning && !GuiScreenPhishingWarning.hasShownMessage) {
						screen = new GuiScreenPhishingWarning(screen);
					}
					this.mc.displayGuiScreen(screen);
				}
				break;
			case PauseMenuCustomizeState.SERVER_INFO_MODE_SHOW_EMBED_OVER_WS:
				if (PauseMenuCustomizeState.serverInfoHash != null) {
					GuiScreen screen = new GuiScreenRecieveServerInfo(this, PauseMenuCustomizeState.serverInfoHash);
					if (!this.mc.gameSettings.hasHiddenPhishWarning && !GuiScreenPhishingWarning.hasShownMessage) {
						screen = new GuiScreenPhishingWarning(screen);
					}
					this.mc.displayGuiScreen(screen);
				}
				break;
			default:
				break;
			}
			break;
		case 11:
			this.mc.displayGuiScreen(new GuiScreenNotifications(this));
			break;
		case 98: {
			// TEMPORARY: hold another chunk of direct memory and touch every page so it is really committed
			ByteBuffer held = EagRuntime.allocateByteBuffer(TEMP_CHUNK_MB * 1024 * 1024);
			for (int i = 0; i < held.capacity(); i += 4096) {
				held.put(i, (byte) 1);
			}
			tempHeldBuffers.add(held);
			break;
		}
		case 99:
			// TEMPORARY: release everything the +MB button grabbed
			for (int i = 0; i < tempHeldBuffers.size(); ++i) {
				EagRuntime.freeByteBuffer(tempHeldBuffers.get(i));
			}
			tempHeldBuffers.clear();
			break;
		}
	}

	/**
	 * Called from the main game loop to update the screen.
	 */
	public void updateScreen() {
		super.updateScreen();
		if (voiceMenuActive()) {
			voiceMenu.updateScreen();
		}
		if (Mouse.isActuallyGrabbed()) {
			Mouse.setGrabbed(false);
		}
		if (notifBellButton != null && mc.player != null) {
			notifBellButton.setUnread(mc.player.connection.getNotifManager().getUnread());
		}
	}

	/**
	 * Draws the screen and all the components in it.
	 */
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		String titleStr = I18n.format("menu.game", new Object[0]);
		int titleStrWidth = fontRendererObj.getStringWidth(titleStr);
		this.drawString(this.fontRendererObj, titleStr, (this.width - titleStrWidth) / 2, 40, 16777215);
		// TEMPORARY memory test read-out
		this.drawCenteredString(this.fontRendererObj, "TEMP memory test: holding " + (tempHeldBuffers.size() * TEMP_CHUNK_MB)
				+ " MB (F3 shows total direct buffers)", this.width / 2, 54, 16776960);
		try {
			if (voiceMenuActive()) {
				if (voiceMenu.isBlockingInput()) {
					super.drawScreen(0, 0, partialTicks);
				} else {
					super.drawScreen(mouseX, mouseY, partialTicks);
				}
				voiceMenu.drawScreen(mouseX, mouseY, partialTicks);
			} else {
				super.drawScreen(mouseX, mouseY, partialTicks);
			}
		} catch (GuiVoiceMenu.AbortedException ex) {
		}
		if (LANServerController.supported() && LANServerController.isLANOpen()) {
			this.drawString(this.fontRendererObj, I18n.format("eaglercraft.lanServer.pauseMenu1") + " "
					+ LANServerController.getCurrentURI(), 6, 6, 0xAAAAAA);
			this.drawString(this.fontRendererObj, I18n.format("eaglercraft.lanServer.pauseMenu2") + " "
					+ LANServerController.getCurrentCode(), 6, 18, 0x55FF55);
		}
		if (PauseMenuCustomizeState.icon_title_L != null) {
			mc.getTextureManager().bindTexture(PauseMenuCustomizeState.icon_title_L);
			GlStateManager.pushMatrix();
			GlStateManager.translate(
					(this.width - titleStrWidth) / 2 - 6 - 16 * PauseMenuCustomizeState.icon_title_L_aspect, 16, 0.0f);
			float f2 = 16.0f / 256.0f;
			GlStateManager.scale(f2 * PauseMenuCustomizeState.icon_title_L_aspect, f2, f2);
			this.drawTexturedModalRect(0, 0, 0, 0, 256, 256);
			GlStateManager.popMatrix();
		}
		if (PauseMenuCustomizeState.icon_title_R != null) {
			mc.getTextureManager().bindTexture(PauseMenuCustomizeState.icon_title_L);
			GlStateManager.pushMatrix();
			GlStateManager.translate((this.width - titleStrWidth) / 2 + titleStrWidth + 6, 16, 0.0f);
			float f2 = 16.0f / 256.0f;
			GlStateManager.scale(f2 * PauseMenuCustomizeState.icon_title_R_aspect, f2, f2);
			this.drawTexturedModalRect(0, 0, 0, 0, 256, 256);
			GlStateManager.popMatrix();
		}
	}
	
	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		try {
			if (voiceMenuActive()) {
				voiceMenu.keyTyped(typedChar, keyCode);
			}
			super.keyTyped(typedChar, keyCode);
		} catch (GuiVoiceMenu.AbortedException ex) {
		}
	}

	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		try {
			if (voiceMenuActive()) {
				voiceMenu.mouseClicked(mouseX, mouseY, mouseButton);
			}
		} catch (GuiVoiceMenu.AbortedException ex) {
			return;
		}
		super.mouseClicked(mouseX, mouseY, mouseButton);
	}

	protected void mouseReleased(int mouseX, int mouseY, int state) {
		try {
			if (voiceMenuActive()) {
				voiceMenu.mouseReleased(mouseX, mouseY, state);
			}
			super.mouseReleased(mouseX, mouseY, state);
		} catch (GuiVoiceMenu.AbortedException ex) {
		}
	}

	public void setWorldAndResolution(net.minecraft.client.Minecraft mc, int width, int height) {
		super.setWorldAndResolution(mc, width, height);
		if (voiceMenu != null) {
			voiceMenu.setResolution(mc, width, height);
		}
	}

	public void confirmClicked(boolean kick, int id) {
		this.mc.displayGuiScreen(this);
		LANServerController.closeLANNoKick();
		if (kick) {
			LANServerController.cleanupLAN();
			SingleplayerServerController.configureLAN(this.mc.world.getWorldInfo().getGameType().getID(), false,
					LANServerController.currentICEServers);
		}
		this.mc.ingameGUI.getChatGUI().printChatMessage(
				new net.minecraft.util.text.TextComponentString(I18n.format("eaglercraft.lanServer.closed")));
		if (this.lanButtonRef != null) {
			this.lanButtonRef.displayString = I18n.format("menu.shareToLan");
		}
	}

	protected boolean isPartOfPauseMenu() {
		return true;
	}
}
