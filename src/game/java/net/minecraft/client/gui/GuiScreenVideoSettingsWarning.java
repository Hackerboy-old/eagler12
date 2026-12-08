package net.minecraft.client.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;

public class GuiScreenVideoSettingsWarning extends GuiScreen {

	private final GuiScreen cont;
	private final int mask;
	private final List<String> messages = new ArrayList<String>();
	private int top = 0;

	public static final int WARNING_VSYNC = 1;
	public static final int WARNING_RENDER_DISTANCE = 2;
	public static final int WARNING_FRAME_LIMIT = 4;

	public GuiScreenVideoSettingsWarning(GuiScreen cont, int mask) {
		this.cont = cont;
		this.mask = mask;
	}

	public void initGui() {
		messages.clear();
		messages.add(TextFormatting.RED + I18n.format("options.badVideoSettingsDetected.title"));
		messages.add(null);
		messages.add(TextFormatting.GRAY + I18n.format("options.badVideoSettingsDetected.0"));
		messages.add(TextFormatting.GRAY + I18n.format("options.badVideoSettingsDetected.1"));
		if ((mask & WARNING_VSYNC) != 0) {
			messages.add(null);
			messages.add(I18n.format("options.badVideoSettingsDetected.vsync.0"));
		}
		if ((mask & WARNING_RENDER_DISTANCE) != 0) {
			messages.add(null);
			messages.add(I18n.format("options.badVideoSettingsDetected.renderDistance.0",
					mc.gameSettings.renderDistanceChunks));
			messages.add(I18n.format("options.badVideoSettingsDetected.renderDistance.1"));
			messages.add(I18n.format("options.badVideoSettingsDetected.renderDistance.2"));
		}
		if ((mask & WARNING_FRAME_LIMIT) != 0) {
			messages.add(null);
			messages.add(I18n.format("options.badVideoSettingsDetected.frameLimit.0", mc.gameSettings.limitFramerate));
		}
		int j = 0;
		for (int i = 0, l = messages.size(); i < l; ++i) {
			j += messages.get(i) != null ? 9 : 5;
		}
		top = this.height / 6 + j / -12;
		j += top;
		buttonList.clear();
		buttonList.add(new GuiButton(0, this.width / 2 - 100, j + 16,
				I18n.format("options.badVideoSettingsDetected.fixSettings")));
		buttonList.add(new GuiButton(1, this.width / 2 - 100, j + 40,
				I18n.format("options.badVideoSettingsDetected.continueAnyway")));
		buttonList.add(new GuiButton(2, this.width / 2 - 100, j + 64,
				I18n.format("options.badVideoSettingsDetected.doNotShowAgain")));
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		int j = 0;
		for (int i = 0, l = messages.size(); i < l; ++i) {
			String str = messages.get(i);
			if (str != null) {
				this.drawCenteredString(fontRendererObj, str, this.width / 2, top + j, 16777215);
				j += 9;
			} else {
				j += 5;
			}
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	protected void actionPerformed(GuiButton button) throws IOException {
		if (button.id == 0) {
			mc.gameSettings.fixBadVideoSettings();
			mc.gameSettings.saveOptions();
			if ((mask & WARNING_RENDER_DISTANCE) != 0) {
				mc.renderGlobal.loadRenderers();
			}
			mc.displayGuiScreen(cont);
		} else if (button.id == 1) {
			mc.displayGuiScreen(cont);
		} else if (button.id == 2) {
			mc.gameSettings.hideVideoSettingsWarning = true;
			mc.gameSettings.saveOptions();
			mc.displayGuiScreen(cont);
		}
	}
}
