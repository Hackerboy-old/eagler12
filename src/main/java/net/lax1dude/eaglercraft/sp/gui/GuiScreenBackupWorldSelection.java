package net.lax1dude.eaglercraft.sp.gui;

import net.lax1dude.eaglercraft.sp.SingleplayerServerController;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListWorldSelectionEntry;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiYesNoCallback;
import net.lax1dude.eaglercraft.profile.EaglerProfile;
import net.minecraft.client.resources.I18n;

public class GuiScreenBackupWorldSelection extends GuiScreen implements GuiYesNoCallback {

	private final GuiScreen selectWorld;
	private final GuiListWorldSelectionEntry worldEntry;
	private GuiButton recreateButton;
	private GuiButton duplicateButton;
	private GuiButton exportButton;
	private GuiButton vanillaExportButton;
	private GuiButton clearPlayersButton;

	public GuiScreenBackupWorldSelection(GuiScreen selectWorld, GuiListWorldSelectionEntry worldEntry) {
		this.selectWorld = selectWorld;
		this.worldEntry = worldEntry;
	}

	public void initGui() {
		this.buttonList.add(this.recreateButton = new GuiButton(1, this.width / 2 - 100, this.height / 4 + 30,
				I18n.format("singleplayer.backup.recreate")));
		this.buttonList.add(this.duplicateButton = new GuiButton(2, this.width / 2 - 100, this.height / 4 + 55,
				I18n.format("singleplayer.backup.duplicate")));
		this.buttonList.add(this.exportButton = new GuiButton(3, this.width / 2 - 100, this.height / 4 + 85,
				I18n.format("singleplayer.backup.export")));
		this.buttonList.add(this.vanillaExportButton = new GuiButton(4, this.width / 2 - 100,
				this.height / 4 + 110, I18n.format("singleplayer.backup.vanilla")));
		this.buttonList.add(this.clearPlayersButton = new GuiButton(5, this.width / 2 - 100,
				this.height / 4 + 135, I18n.format("singleplayer.backup.clearPlayerData")));
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 4 + 165,
				I18n.format("gui.cancel")));
	}

	protected void actionPerformed(GuiButton button) {
		if (!button.enabled) {
			return;
		}

		String folder = this.worldEntry.getWorldSummary().getFileName();
		switch (button.id) {
		case 0:
			this.mc.displayGuiScreen(this.selectWorld);
			break;
		case 1:
			this.worldEntry.recreateWorld();
			break;
		case 2:
			if (SingleplayerServerController.duplicateWorld(folder,
					this.worldEntry.getWorldSummary().getDisplayName() + " " + I18n.format("singleplayer.backup.copySuffix"))) {
				this.mc.displayGuiScreen(new GuiScreenIntegratedServerBusy(this.selectWorld,
						"singleplayer.busy.duplicating", "singleplayer.failed.duplicating",
						SingleplayerServerController::isReady));
			}
			break;
		case 3:
			this.mc.displayGuiScreen(new GuiScreenExportWorld(this, folder, false));
			break;
		case 4:
			this.mc.displayGuiScreen(new GuiScreenExportWorld(this, folder, true));
			break;
		case 5:
			this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("singleplayer.backup.clearPlayerData.warning1"),
					I18n.format("singleplayer.backup.clearPlayerData.warning2",
							this.worldEntry.getWorldSummary().getDisplayName(), EaglerProfile.getName()),
					0));
			break;
		}
	}

	public void confirmClicked(boolean result, int id) {
		if (result) {
			SingleplayerServerController.clearPlayerData(this.worldEntry.getWorldSummary().getFileName());
			this.mc.displayGuiScreen(new GuiScreenIntegratedServerBusy(this.selectWorld,
					"singleplayer.busy.clearplayers", "singleplayer.failed.clearplayers",
					SingleplayerServerController::isReady));
		} else {
			this.mc.displayGuiScreen(this);
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj,
				I18n.format("singleplayer.backup.title", this.worldEntry.getWorldSummary().getDisplayName()),
				this.width / 2, this.height / 4, 16777215);

		String tooltip = null;
		if (this.recreateButton.isMouseOver()) {
			tooltip = I18n.format("singleplayer.backup.recreate.tooltip");
		} else if (this.duplicateButton.isMouseOver()) {
			tooltip = I18n.format("singleplayer.backup.duplicate.tooltip");
		} else if (this.exportButton.isMouseOver()) {
			tooltip = I18n.format("singleplayer.backup.export.tooltip");
		} else if (this.vanillaExportButton.isMouseOver()) {
			tooltip = I18n.format("singleplayer.backup.vanilla.tooltip");
		} else if (this.clearPlayersButton.isMouseOver()) {
			tooltip = I18n.format("singleplayer.backup.clearPlayerData.tooltip");
		}
		if (tooltip != null) {
			this.drawCenteredString(this.fontRendererObj, tooltip, this.width / 2, this.height / 4 + 18, 0xDDDDAA);
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
