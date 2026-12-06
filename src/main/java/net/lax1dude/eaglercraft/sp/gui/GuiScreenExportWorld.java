package net.lax1dude.eaglercraft.sp.gui;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.sp.IntegratedServerState;
import net.lax1dude.eaglercraft.sp.SingleplayerServerController;
import net.lax1dude.eaglercraft.sp.ipc.IPCPacket05RequestData;
import net.lax1dude.eaglercraft.sp.ipc.IPCPacket15Crashed;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

/**
 * Asks the integrated server worker to export a world and then hands the
 * resulting archive to the browser (or desktop runtime) as a download.
 */
public class GuiScreenExportWorld extends GuiScreen {

	private final GuiScreen parent;
	/** The real folder name of the world, exactly as stored on disk. */
	private final String worldFolder;
	private final boolean vanilla;
	private boolean started;
	private boolean failed;
	private String errorMessage;

	public GuiScreenExportWorld(GuiScreen parent, String worldFolder) {
		this(parent, worldFolder, false);
	}

	public GuiScreenExportWorld(GuiScreen parent, String worldFolder, boolean vanilla) {
		this.parent = parent;
		this.worldFolder = worldFolder;
		this.vanilla = vanilla;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 2 + 40,
				I18n.format(this.failed ? "gui.done" : "gui.cancel")));
	}

	public void updateScreen() {
		if (this.failed) {
			return;
		}
		if (!this.started) {
			this.started = true;
			byte request = this.vanilla ? IPCPacket05RequestData.REQUEST_LEVEL_MCA
					: IPCPacket05RequestData.REQUEST_LEVEL_EAG;
			if (!SingleplayerServerController.exportWorld(this.worldFolder, request)) {
				fail(I18n.format("add.worldExport.worldBusy"));
			}
			return;
		}

		byte[] response = SingleplayerServerController.getExportResponse();
		if (response != null) {
			EagRuntime.downloadFileWithName(fileName(), response);
			this.mc.displayGuiScreen(this.parent);
			return;
		}

		if (SingleplayerServerController.getStatusState() != IntegratedServerState.WORLD_EXPORTING) {
			// the worker reported a failure (or something else ended the export task)
			String message = null;
			IPCPacket15Crashed error = SingleplayerServerController.worldStatusError();
			if (error != null) {
				message = error.crashReport;
			}
			SingleplayerServerController.didLastCallFail();
			fail(message);
		}
	}

	private void fail(String message) {
		this.failed = true;
		this.errorMessage = message;
		this.initGui();
	}

	private String fileName() {
		return sanitize(this.worldFolder) + (this.vanilla ? ".zip" : ".epk");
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
					this.height / 2 - 20, 0xFF8888);
			String message = this.errorMessage == null ? I18n.format("add.worldExport.unknownError")
					: this.errorMessage;
			int nl = message.indexOf('\n');
			if (nl > 0) {
				message = message.substring(0, nl);
			}
			this.drawCenteredString(this.fontRendererObj, message, this.width / 2, this.height / 2, 0xFFFFFF);
		} else {
			this.drawCenteredString(this.fontRendererObj,
					I18n.format(this.vanilla ? "singleplayer.busy.exporting.2" : "singleplayer.busy.exporting.1"),
					this.width / 2, this.height / 2 - 20, 0xFFFFFF);
			String status = SingleplayerServerController.worldStatusString();
			if (status != null && status.length() > 0) {
				this.drawCenteredString(this.fontRendererObj, I18n.format(status), this.width / 2,
						this.height / 2, 0xBBBBBB);
			}
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private static String sanitize(String name) {
		if (name == null) {
			return "world";
		}
		StringBuilder sb = new StringBuilder(name.length());
		for (int i = 0, l = name.length(); i < l; ++i) {
			char c = name.charAt(i);
			if (c == '\\' || c == '/' || c == ':' || c == '*' || c == '?' || c == '"' || c == '<' || c == '>'
					|| c == '|' || c < 32) {
				sb.append('_');
			} else {
				sb.append(c);
			}
		}
		String s = sb.toString().trim();
		return s.length() == 0 ? "world" : s;
	}
}
