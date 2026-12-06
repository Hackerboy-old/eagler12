package net.lax1dude.eaglercraft.voice;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.EaglercraftUUID;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

public class GuiVoiceMenu extends GuiScreen {

	private final GuiScreen parent;
	private boolean changingPTTKey;
	private final List<EaglercraftUUID> recentPlayers = new ArrayList<>();

	public GuiVoiceMenu(GuiScreen parent) {
		this.parent = parent;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 100;
		int y = this.height / 4;
		this.buttonList.add(new GuiButton(0, x, y, 200, 20, channelLabel()));
		this.buttonList.add(new GuiButton(1, x, y + 24, 98, 20, "Range -"));
		this.buttonList.add(new GuiButton(2, x + 102, y + 24, 98, 20, "Range +"));
		this.buttonList.add(new GuiButton(3, x, y + 48, 98, 20, "Listen volume -"));
		this.buttonList.add(new GuiButton(4, x + 102, y + 48, 98, 20, "Listen volume +"));
		this.buttonList.add(new GuiButton(5, x, y + 72, 98, 20, "Mic volume -"));
		this.buttonList.add(new GuiButton(6, x + 102, y + 72, 98, 20, "Mic volume +"));
		this.buttonList.add(new GuiButton(7, x, y + 96, 200, 20, pttLabel()));

		recentPlayers.clear();
		recentPlayers.addAll(VoiceClientController.getVoiceRecent());
		int rows = Math.max(0, Math.min(5, (this.height - y - 152) / 22));
		for (int i = 0; i < Math.min(rows, recentPlayers.size()); ++i) {
			EaglercraftUUID peer = recentPlayers.get(i);
			boolean muted = VoiceClientController.getVoiceMuted().contains(peer);
			this.buttonList.add(new GuiButton(20 + i, x, y + 120 + i * 22, 200, 20,
					(muted ? "Unmute " : "Mute ") + VoiceClientController.getVoiceUsername(peer)));
		}

		this.buttonList.add(new GuiButton(8, x, this.height - 28, 200, 20, I18n.format("gui.done")));
		this.buttonList.get(0).enabled = VoiceClientController.isSupported();
	}

	private String channelLabel() {
		return "Voice: " + VoiceClientController.getVoiceChannel().name();
	}

	private String pttLabel() {
		return changingPTTKey ? "Press a key..." : "Push to talk: "
				+ net.lax1dude.eaglercraft.Keyboard.getKeyName(this.mc.gameSettings.keyBindVoicePTT.getKeyCode());
	}

	@Override
	protected void actionPerformed(GuiButton button) throws IOException {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case 0:
			EnumVoiceChannelType channel = VoiceClientController.getVoiceChannel();
			VoiceClientController.setVoiceChannel(channel == EnumVoiceChannelType.NONE ? EnumVoiceChannelType.PROXIMITY
					: channel == EnumVoiceChannelType.PROXIMITY ? EnumVoiceChannelType.GLOBAL : EnumVoiceChannelType.NONE);
			break;
		case 1:
		case 2:
			this.mc.gameSettings.voiceListenRadius = Math.max(5,
					Math.min(22, this.mc.gameSettings.voiceListenRadius + (button.id == 1 ? -1 : 1)));
			VoiceClientController.setVoiceProximity(this.mc.gameSettings.voiceListenRadius);
			break;
		case 3:
		case 4:
			this.mc.gameSettings.voiceListenVolume = Math.max(0.0F,
					Math.min(1.0F, this.mc.gameSettings.voiceListenVolume + (button.id == 3 ? -0.05F : 0.05F)));
			VoiceClientController.setVoiceListenVolume(this.mc.gameSettings.voiceListenVolume);
			break;
		case 5:
		case 6:
			this.mc.gameSettings.voiceSpeakVolume = Math.max(0.0F,
					Math.min(1.0F, this.mc.gameSettings.voiceSpeakVolume + (button.id == 5 ? -0.05F : 0.05F)));
			VoiceClientController.setVoiceSpeakVolume(this.mc.gameSettings.voiceSpeakVolume);
			break;
		case 7:
			changingPTTKey = true;
			break;
		case 8:
			this.mc.gameSettings.saveOptions();
			this.mc.displayGuiScreen(parent);
			return;
		default:
			if (button.id >= 20 && button.id - 20 < recentPlayers.size()) {
				EaglercraftUUID peer = recentPlayers.get(button.id - 20);
				VoiceClientController.setVoiceMuted(peer, !VoiceClientController.getVoiceMuted().contains(peer));
			}
			break;
		}
		this.mc.gameSettings.saveOptions();
		this.initGui();
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (changingPTTKey) {
			if (keyCode != 1 && keyCode != 0) {
				this.mc.gameSettings.keyBindVoicePTT.setKeyCode(keyCode);
				net.minecraft.client.settings.KeyBinding.resetKeyBindingArrayAndHash();
				this.mc.gameSettings.saveOptions();
			}
			changingPTTKey = false;
			this.initGui();
			return;
		}
		if (keyCode == 1) {
			this.mc.displayGuiScreen(parent);
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, "Voice Chat", this.width / 2, this.height / 4 - 20, 0xFFFFFF);
		if (!VoiceClientController.isClientSupported()) {
			this.drawCenteredString(this.fontRendererObj, "Voice is unavailable on this client.", this.width / 2,
					this.height / 4 - 8, 0xFF7777);
		} else if (!VoiceClientController.isServerSupported()) {
			this.drawCenteredString(this.fontRendererObj, "This server has not enabled voice chat.", this.width / 2,
					this.height / 4 - 8, 0xFF7777);
		} else if (VoiceClientController.getVoiceStatus() == EnumVoiceChannelStatus.UNAVAILABLE) {
			this.drawCenteredString(this.fontRendererObj, "Microphone access was denied.", this.width / 2,
					this.height / 4 - 8, 0xFF7777);
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	@Override
	public void onGuiClosed() {
		changingPTTKey = false;
		VoiceClientController.activateVoice(false);
	}
}
