package net.lax1dude.eaglercraft.voice;

import net.lax1dude.eaglercraft.EaglercraftUUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;

public class GuiVoiceOverlay extends Gui {

	private final Minecraft mc;

	public GuiVoiceOverlay(Minecraft mc) {
		this.mc = mc;
	}

	public void drawOverlay() {
		EnumVoiceChannelType channel = VoiceClientController.getVoiceChannel();
		if (mc.player == null || mc.world == null || channel == EnumVoiceChannelType.NONE
				|| VoiceClientController.getVoiceStatus() == EnumVoiceChannelStatus.UNAVAILABLE
				|| mc.currentScreen != null) {
			return;
		}
		String label = "Voice " + channel.name().toLowerCase() + " ["
				+ net.lax1dude.eaglercraft.Keyboard.getKeyName(mc.gameSettings.keyBindVoicePTT.getKeyCode()) + "]";
		int color = mc.gameSettings.keyBindVoicePTT.isKeyDown() ? 0xFFFF5555 : 0xFFE0E0E0;
		drawString(mc.fontRendererObj, label, 6, 6, color);
		int line = 18;
		for (EaglercraftUUID peer : VoiceClientController.getVoiceSpeaking()) {
			if (line > 62) {
				break;
			}
			if (!VoiceClientController.getVoiceMuted().contains(peer)) {
				drawString(mc.fontRendererObj, VoiceClientController.getVoiceUsername(peer), 6, line, 0xFFAAFFAA);
				line += 10;
			}
		}
	}
}
