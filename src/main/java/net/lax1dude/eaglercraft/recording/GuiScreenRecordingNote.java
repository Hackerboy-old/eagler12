package net.lax1dude.eaglercraft.recording;

import java.io.IOException;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

/**
 * Shown once before the recording settings, with a tip for playing back videos
 */
public class GuiScreenRecordingNote extends GuiScreen {

	private final GuiScreen cont;

	public static boolean hasShown = false;

	public GuiScreenRecordingNote(GuiScreen cont) {
		this.cont = cont;
	}

	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 6 + 108, I18n.format("gui.done")));
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, I18n.format("eaglercraft.options.recordingNote.title"),
				this.width / 2, 70, 11184810);
		this.drawCenteredString(this.fontRendererObj, I18n.format("eaglercraft.options.recordingNote.text0"),
				this.width / 2, 90, 16777215);
		this.drawCenteredString(this.fontRendererObj, I18n.format("eaglercraft.options.recordingNote.text1"),
				this.width / 2, 102, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	protected void actionPerformed(GuiButton button) throws IOException {
		if (button.id == 0) {
			hasShown = true;
			this.mc.displayGuiScreen(this.cont);
		}
	}

}
