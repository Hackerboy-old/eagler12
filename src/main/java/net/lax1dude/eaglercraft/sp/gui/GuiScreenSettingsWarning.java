package net.lax1dude.eaglercraft.sp.gui;

import java.io.IOException;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiVideoSettings;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

public class GuiScreenSettingsWarning extends GuiScreen {
	private final GuiScreen parent;
	private final GameSettings settings;

	public GuiScreenSettingsWarning(GuiScreen parent, GameSettings settings) {
		this.parent = parent;
		this.settings = settings;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(1, this.width / 2 - 155, this.height - 40, 150, 20,
				I18n.format("add.settingsWarning.continue")));
		this.buttonList.add(new GuiButton(2, this.width / 2 + 5, this.height - 40, 150, 20,
				I18n.format("gui.cancel")));
		this.buttonList.add(new GuiButton(3, this.width / 2 - 100, this.height - 64, 200, 20,
				I18n.format(this.settings.videoSettingsWarningDismissed
						? "add.settingsWarning.dontShowAgainOn"
						: "add.settingsWarning.dontShowAgainOff")));
	}

	protected void actionPerformed(GuiButton button) {
		if (button.id == 1) {
			this.settings.saveOptions();
			this.mc.displayGuiScreen(new GuiVideoSettings(this.parent, this.settings));
		} else if (button.id == 2) {
			this.mc.displayGuiScreen(this.parent);
		} else if (button.id == 3) {
			this.settings.videoSettingsWarningDismissed = !this.settings.videoSettingsWarningDismissed;
			this.settings.saveOptions();
			this.initGui();
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, I18n.format("add.settingsWarning.title"),
				this.width / 2, this.height / 2 - 40, 16777215);
		this.drawCenteredString(this.fontRendererObj, I18n.format("add.settingsWarning.message"),
				this.width / 2, this.height / 2 - 20, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == 1) {
			this.mc.displayGuiScreen(this.parent);
		}
	}
}
