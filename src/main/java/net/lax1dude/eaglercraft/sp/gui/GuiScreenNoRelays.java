package net.lax1dude.eaglercraft.sp.gui;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

/** Shown when no relay could be reached to host or join a shared world. */
public class GuiScreenNoRelays extends GuiScreen {

	private final GuiScreen parent;
	private final String titleKey;

	public GuiScreenNoRelays(GuiScreen parent, String titleKey) {
		this.parent = parent;
		this.titleKey = titleKey;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 2 + 20, 200, 20,
				I18n.format("eaglercraft.directConnect.lanWorldRelay")));
		this.buttonList.add(new GuiButton(1, this.width / 2 - 100, this.height / 2 + 46, 200, 20,
				I18n.format("gui.cancel")));
	}

	@Override
	protected void actionPerformed(GuiButton button) {
		if (button.id == 0) {
			this.mc.displayGuiScreen(new GuiScreenRelaySettings(this.parent));
		} else if (button.id == 1) {
			this.mc.displayGuiScreen(this.parent);
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, I18n.format(this.titleKey), this.width / 2,
				this.height / 2 - 30, 0xFF8888);
		this.drawCenteredString(this.fontRendererObj, I18n.format("eaglercraft.noRelay.noRelay2"), this.width / 2,
				this.height / 2 - 10, 0xFFFFFF);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
