package net.lax1dude.eaglercraft.sp.gui;

import java.io.IOException;

import net.lax1dude.eaglercraft.sp.lan.LANServerController;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

public class GuiScreenLANConnect extends GuiScreen {

	private final GuiScreen parent;
	private GuiTextField code;

	public GuiScreenLANConnect(GuiScreen parent) {
		this.parent = parent;
	}

	@Override
	public void initGui() {
		buttonList.clear();
		buttonList.add(new GuiButton(0, width / 2 - 100, height / 2 + 42, 98, 20,
				I18n.format("eaglercraft.directConnect.lanWorldJoin")));
		buttonList.add(new GuiButton(1, width / 2 + 2, height / 2 + 42, 98, 20,
				I18n.format("gui.cancel")));
		buttonList.add(new GuiButton(2, width / 2 - 100, height / 2 + 68, 200, 20,
				I18n.format("eaglercraft.directConnect.lanWorldRelay")));
		code = new GuiTextField(0, fontRendererObj, width / 2 - 100, height / 2 + 12, 200, 20);
		code.setMaxStringLength(255);
		code.setFocused(true);
	}

	@Override
	protected void actionPerformed(GuiButton button) throws IOException {
		if (button.id == 1) {
			mc.displayGuiScreen(parent);
		} else if (button.id == 2) {
			mc.displayGuiScreen(new GuiScreenRelaySettings(this));
		} else if (button.id == 0 && !code.getText().trim().isEmpty()) {
			mc.displayGuiScreen(new GuiScreenLANConnecting(parent, code.getText().trim()));
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (code.textboxKeyTyped(typedChar, keyCode)) {
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		code.mouseClicked(mouseX, mouseY, mouseButton);
	}

	@Override
	public void updateScreen() {
		code.updateCursorCounter();
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawDefaultBackground();
		drawCenteredString(fontRendererObj, I18n.format("eaglercraft.directConnect.lanWorld"), width / 2,
				height / 2 - 30, 0xFFFFFF);
		drawCenteredString(fontRendererObj, I18n.format("eaglercraft.directConnect.lanWorldCode"), width / 2,
				height / 2 - 6, 0xFFFFFF);
		code.drawTextBox();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
