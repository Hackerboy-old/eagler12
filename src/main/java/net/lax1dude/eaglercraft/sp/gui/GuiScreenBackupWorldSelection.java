package net.lax1dude.eaglercraft.sp.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListWorldSelectionEntry;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

public class GuiScreenBackupWorldSelection extends GuiScreen {

	private final GuiScreen selectWorld;
	private final GuiListWorldSelectionEntry worldEntry;
	private GuiButton duplicateButton;
	private GuiButton vanillaExportButton;

	public GuiScreenBackupWorldSelection(GuiScreen selectWorld, GuiListWorldSelectionEntry worldEntry) {
		this.selectWorld = selectWorld;
		this.worldEntry = worldEntry;
	}

	public void initGui() {
		this.buttonList.add(new GuiButton(1, this.width / 2 - 100, this.height / 4 + 30,
				I18n.format("singleplayer.backup.recreate")));
		this.buttonList.add(this.duplicateButton = new GuiButton(2, this.width / 2 - 100, this.height / 4 + 55,
				I18n.format("singleplayer.backup.duplicate")));
		this.buttonList.add(new GuiButton(3, this.width / 2 - 100, this.height / 4 + 85,
				I18n.format("singleplayer.backup.export")));
		this.buttonList.add(this.vanillaExportButton = new GuiButton(4, this.width / 2 - 100,
				this.height / 4 + 110, I18n.format("singleplayer.backup.vanilla")));
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 4 + 145,
				I18n.format("gui.cancel")));
		this.duplicateButton.enabled = false;
		this.vanillaExportButton.enabled = false;
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}

		switch (button.id) {
		case 0:
			this.mc.displayGuiScreen(this.selectWorld);
			break;
		case 1:
			this.worldEntry.recreateWorld();
			break;
		case 3:
			this.mc.displayGuiScreen(new GuiScreenExportWorld(this, this.worldEntry.getWorldSummary().getFileName()));
			break;
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				I18n.format("singleplayer.backup.title", this.worldEntry.getWorldSummary().getDisplayName()),
				this.width / 2, this.height / 4, 16777215);

		String tooltip = null;
		if (this.duplicateButton.isMouseOver()) {
			tooltip = I18n.format("singleplayer.backup.duplicate.tooltip");
		} else if (this.vanillaExportButton.isMouseOver()) {
			tooltip = I18n.format("singleplayer.backup.vanilla.tooltip");
		}
		if (tooltip != null) {
			this.drawCenteredString(this.fontRendererObj, tooltip, this.width / 2, this.height / 4 + 18, 0xDDDDAA);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
