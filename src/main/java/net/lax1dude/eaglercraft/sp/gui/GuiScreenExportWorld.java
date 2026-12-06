package net.lax1dude.eaglercraft.sp.gui;

import java.io.IOException;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.sp.SingleplayerServerController;
import net.lax1dude.eaglercraft.sp.IntegratedServerState;
import net.lax1dude.eaglercraft.sp.ipc.IPCPacket15Crashed;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

public class GuiScreenExportWorld extends GuiScreen {
	private final GuiScreen parent;
	private final String worldName;
	private boolean started;
	private boolean finished;
	private boolean failed;
	private String errorMessage;

	public GuiScreenExportWorld(GuiScreen parent, String worldName) {
		this.parent = parent;
		this.worldName = sanitize(worldName);
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height - 40,
				I18n.format("gui.cancel")));
	}

	public void updateScreen() {
		if (!this.started) {
			this.started = true;
			if (!SingleplayerServerController.exportWorld(this.worldName)) {
				this.failed = true;
				this.errorMessage = I18n.format("add.worldExport.worldBusy");
			}
		} else if (!this.finished && !this.failed) {
			byte[] response = SingleplayerServerController.getExportResponse();
			if (response != null) {
				this.finished = true;
				String safeName = sanitize(this.worldName);
				EagRuntime.downloadFileWithName(safeName + ".epk", response);
				this.mc.displayGuiScreen(this.parent);
				return;
			}

			if (SingleplayerServerController.getStatusState() != IntegratedServerState.WORLD_EXPORTING) {
				IPCPacket15Crashed error = SingleplayerServerController.worldStatusError();
				if (error != null) {
					this.failed = true;
					this.errorMessage = error.crashReport;
				}
			}
		}
	}

	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			this.mc.displayGuiScreen(this.parent);
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		if (this.failed) {
			this.drawCenteredString(this.fontRendererObj, I18n.format("add.worldExport.failed"), this.width / 2,
					this.height / 2 - 20, 16777215);
			this.drawCenteredString(this.fontRendererObj,
			this.errorMessage == null ? I18n.format("add.worldExport.unknownError") : this.errorMessage,
					this.width / 2, this.height / 2, 16777215);
		} else {
			this.drawCenteredString(this.fontRendererObj, I18n.format("add.worldExport.progress"),
					this.width / 2, this.height / 2 - 20, 16777215);
			this.drawCenteredString(this.fontRendererObj,
					SingleplayerServerController.worldStatusString(), this.width / 2, this.height / 2, 16777215);
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private static String sanitize(String name) {
		if (name == null) {
			return "world";
		}
		String s = name.replace('\\', '_').replace('/', '_').replace(' ', '_');
		s = s.replace(':', '_').replace('*', '_').replace('?', '_').replace('\"', '_');
		s = s.replace('<', '_').replace('>', '_').replace('|', '_');
		return s.length() == 0 ? "world" : s;
	}
}
