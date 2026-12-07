package net.minecraft.client.gui;

import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import java.io.IOException;
import javax.annotation.Nullable;

import net.lax1dude.eaglercraft.sp.gui.GuiScreenCreateWorldSelection;
import net.minecraft.client.resources.I18n;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GuiWorldSelection extends GuiScreen {
	private static final Logger LOGGER = LogManager.getLogger();

	/** The screen to return to when this closes (always Main Menu). */
	protected GuiScreen prevScreen;
	protected String title = "Select world";

	/**
	 * Tooltip displayed a world whose version is different from this client's
	 */
	private String worldVersTooltip;
	private GuiButton deleteButton;
	private GuiButton selectButton;
	private GuiButton renameButton;
	private GuiButton backupButton;
	private GuiListWorldSelection selectionList;

	public GuiWorldSelection(GuiScreen screenIn) {
		this.prevScreen = screenIn;
	}

	/**
	 * Adds the buttons (and other controls) to the screen in question. Called when
	 * the GUI is displayed and when the window resizes, the buttonList is cleared
	 * beforehand.
	 */
	public void initGui() {
		this.title = I18n.format("selectWorld.title");
		this.selectionList = new GuiListWorldSelection(this, this.mc, this.width, this.height, 32, this.height - 64,
				36);
		this.postInit();
	}

	/**
	 * Handles mouse input.
	 */
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		this.selectionList.handleMouseInput();
	}

	public void postInit() {
		this.selectButton = this.addButton(
				new GuiButton(1, this.width / 2 - 154, this.height - 52, 150, 20, I18n.format("selectWorld.select")));
		this.addButton(
				new GuiButton(3, this.width / 2 + 4, this.height - 52, 150, 20, I18n.format("selectWorld.create")));
		this.renameButton = this.addButton(
				new GuiButton(4, this.width / 2 - 154, this.height - 28, 72, 20, I18n.format("selectWorld.rename")));
		this.deleteButton = this.addButton(
				new GuiButton(2, this.width / 2 - 76, this.height - 28, 72, 20, I18n.format("selectWorld.delete")));
		this.backupButton = this.addButton(
				new GuiButton(5, this.width / 2 + 4, this.height - 28, 72, 20, I18n.format("selectWorld.backup")));
		this.addButton(new GuiButton(0, this.width / 2 + 82, this.height - 28, 72, 20, I18n.format("gui.cancel")));
		this.selectButton.enabled = false;
		this.deleteButton.enabled = false;
		this.renameButton.enabled = false;
		this.backupButton.enabled = false;
	}

	/**
	 * Called by the controls from the buttonList when activated. (Mouse pressed for
	 * buttons)
	 */
	protected void actionPerformed(GuiButton button) throws IOException {
		if (button.enabled) {
			GuiListWorldSelectionEntry guilistworldselectionentry = this.selectionList.getSelectedWorld();

			if (button.id == 2) {
				if (guilistworldselectionentry != null) {
					guilistworldselectionentry.deleteWorld();
				}
			} else if (button.id == 1) {
				if (guilistworldselectionentry != null) {
					guilistworldselectionentry.joinWorld();
				}
			} else if (button.id == 3) {
				this.mc.displayGuiScreen(new GuiScreenCreateWorldSelection(this));
			} else if (button.id == 4) {
				if (guilistworldselectionentry != null) {
					guilistworldselectionentry.editWorld();
				}
			} else if (button.id == 0) {
				this.mc.displayGuiScreen(this.prevScreen);
			} else if (button.id == 5 && guilistworldselectionentry != null) {
				this.mc.displayGuiScreen(new net.lax1dude.eaglercraft.sp.gui.GuiScreenBackupWorldSelection(this,
						guilistworldselectionentry));
			}
		}
	}

	/**
	 * Draws the screen and all the components in it.
	 */
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.worldVersTooltip = null;
		this.selectionList.drawScreen(mouseX, mouseY, partialTicks);
		this.drawCenteredString(this.fontRendererObj, this.title, this.width / 2, 20, 16777215);

		net.lax1dude.eaglercraft.opengl.GlStateManager.pushMatrix();
		net.lax1dude.eaglercraft.opengl.GlStateManager.scale(0.75f, 0.75f, 0.75f);
		String joinText = I18n.format("eaglercraft.directConnect.lanWorld");
		int joinWidth = this.mc.fontRendererObj.getStringWidth(joinText);
		boolean joinHover = mouseX > 1 && mouseY > 1 && mouseX < (joinWidth * 3 / 4) + 7 && mouseY < 12;
		if (joinHover) {
			net.lax1dude.eaglercraft.Mouse.showCursor(net.lax1dude.eaglercraft.internal.EnumCursorType.HAND);
		}
		this.drawString(this.mc.fontRendererObj, net.minecraft.util.text.TextFormatting.UNDERLINE + joinText, 5, 5,
				joinHover ? 0xFFEEEE22 : 0xFFCCCCCC);
		net.lax1dude.eaglercraft.opengl.GlStateManager.popMatrix();

		super.drawScreen(mouseX, mouseY, partialTicks);

		if (this.worldVersTooltip != null) {
			this.drawHoveringText(Lists.newArrayList(Splitter.on("\n").split(this.worldVersTooltip)), mouseX, mouseY);
		}
	}

	public void onGuiClosed() {
		if (this.selectionList != null) {
			for (GuiListWorldSelectionEntry entry : this.selectionList.entriesSnapshot()) {
				entry.releaseIcon();
			}
		}
	}

	/**
	 * Called when the mouse is clicked. Args : mouseX, mouseY, clickedButton
	 */
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		this.selectionList.mouseClicked(mouseX, mouseY, mouseButton);
		String joinText = I18n.format("eaglercraft.directConnect.lanWorld");
		int joinWidth = this.mc.fontRendererObj.getStringWidth(joinText);
		if (mouseX > 2 && mouseY > 2 && mouseX < (joinWidth * 3 / 4) + 5 && mouseY < 12) {
			if (net.lax1dude.eaglercraft.sp.lan.LANServerController.supported()) {
				this.mc.displayGuiScreen(net.lax1dude.eaglercraft.sp.gui.GuiScreenLANInfo
						.showLANInfoScreen(new net.lax1dude.eaglercraft.sp.gui.GuiScreenLANConnect(this)));
			} else {
				this.mc.displayGuiScreen(new net.lax1dude.eaglercraft.sp.gui.GuiScreenLANNotSupported(this));
			}
			this.mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord
					.getMasterRecord(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
		}
	}

	/**
	 * Called when a mouse button is released.
	 */
	protected void mouseReleased(int mouseX, int mouseY, int state) {
		super.mouseReleased(mouseX, mouseY, state);
		this.selectionList.mouseReleased(mouseX, mouseY, state);
	}

	/**
	 * Called back by selectionList when we call its drawScreen method, from ours.
	 */
	public void setVersionTooltip(String p_184861_1_) {
		this.worldVersTooltip = p_184861_1_;
	}

	public void selectWorld(@Nullable GuiListWorldSelectionEntry entry) {
		boolean flag = entry != null;
		if (this.selectButton != null) {
			this.selectButton.enabled = flag;
		}
		if (this.deleteButton != null) {
			this.deleteButton.enabled = flag;
		}
		if (this.renameButton != null) {
			this.renameButton.enabled = flag;
		}
		if (this.backupButton != null) {
			this.backupButton.enabled = flag;
		}
	}
}
