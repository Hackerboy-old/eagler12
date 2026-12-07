package net.lax1dude.eaglercraft.sp.gui;

import java.io.IOException;
import java.util.List;

import net.lax1dude.eaglercraft.sp.relay.RelayEntry;
import net.lax1dude.eaglercraft.sp.relay.RelayManager;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

public class GuiScreenRelaySettings extends GuiScreen {

	private final GuiScreen parent;
	private GuiTextField address;
	private GuiTextField comment;
	private int selected = -1;

	public GuiScreenRelaySettings(GuiScreen parent) {
		this.parent = parent;
	}

	@Override
	public void initGui() {
		buttonList.clear();
		buttonList.add(new GuiButton(0, width / 2 - 100, height - 28, 200, 20, I18n.format("gui.done")));
		buttonList.add(new GuiButton(1, width / 2 - 100, height - 54, 200, 20,
				I18n.format("eaglercraft.networkSettings.add")));
		buttonList.add(new GuiButton(2, width / 2 - 100, height - 80, 98, 20,
				I18n.format("eaglercraft.networkSettings.default")));
		buttonList.add(new GuiButton(3, width / 2 + 2, height - 80, 98, 20,
				I18n.format("eaglercraft.networkSettings.delete")));
		buttonList.add(new GuiButton(4, width / 2 - 100, 32, 200, 20,
				I18n.format("eaglercraft.networkSettings.loadDefaults")));
		address = new GuiTextField(0, fontRendererObj, width / 2 - 100, height - 134, 200, 18);
		address.setMaxStringLength(512);
		comment = new GuiTextField(1, fontRendererObj, width / 2 - 100, height - 109, 200, 18);
		comment.setMaxStringLength(128);
		updateButtons();
	}

	@Override
	protected void actionPerformed(GuiButton button) throws IOException {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case 0:
			mc.displayGuiScreen(parent);
			break;
		case 1:
			String url = address.getText().trim();
			if (url.startsWith("wss://") || url.startsWith("ws://")) {
				String name = comment.getText().trim();
				if (name.isEmpty()) {
					name = url;
				}
				RelayManager.relayManager.add(url, name, RelayManager.relayManager.count() == 0);
				address.setText("");
				comment.setText("");
				selected = -1;
				initGui();
			}
			break;
		case 2:
			RelayManager.relayManager.setPrimary(selected);
			selected = 0;
			break;
		case 3:
			RelayManager.relayManager.remove(selected);
			selected = -1;
			break;
		case 4:
			RelayManager.relayManager.loadDefaults();
			break;
		}
	}

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (address.textboxKeyTyped(typedChar, keyCode) || comment.textboxKeyTyped(typedChar, keyCode)) {
			return;
		}
		super.keyTyped(typedChar, keyCode);
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		address.mouseClicked(mouseX, mouseY, mouseButton);
		comment.mouseClicked(mouseX, mouseY, mouseButton);
		List<RelayEntry> relays = RelayManager.relayManager.getRelays();
		int top = 58;
		for (int i = 0; i < relays.size(); ++i) {
			if (mouseY >= top + i * 22 && mouseY < top + i * 22 + 20) {
				selected = i;
				break;
			}
		}
		updateButtons();
	}

	private void updateButtons() {
		if (buttonList.size() >= 4) {
			buttonList.get(2).enabled = selected >= 0;
			buttonList.get(3).enabled = selected >= 0;
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawDefaultBackground();
		drawCenteredString(fontRendererObj, I18n.format("eaglercraft.networkSettings.title"), width / 2, 20, 0xFFFFFF);
		List<RelayEntry> relays = RelayManager.relayManager.getRelays();
		for (int i = 0; i < relays.size(); ++i) {
			RelayEntry entry = relays.get(i);
			int y = 58 + i * 22;
			int color = i == selected ? 0xFFFF55 : 0xFFFFFF;
			drawString(fontRendererObj, (entry.primary ? "* " : "  ") + entry.comment, width / 2 - 100, y, color);
			drawString(fontRendererObj, entry.address, width / 2 - 100, y + 10, 0xAAAAAA);
		}
		drawString(fontRendererObj, I18n.format("eaglercraft.addRelay.address"), width / 2 - 100, height - 148, 0xFFFFFF);
		address.drawTextBox();
		drawString(fontRendererObj, I18n.format("eaglercraft.addRelay.name"), width / 2 - 100, height - 123, 0xFFFFFF);
		comment.drawTextBox();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
