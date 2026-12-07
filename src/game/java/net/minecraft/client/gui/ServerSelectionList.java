package net.minecraft.client.gui;

import com.google.common.collect.Lists;
import java.util.List;
import net.lax1dude.eaglercraft.sp.lan.LANServerController;
import net.lax1dude.eaglercraft.sp.lan.LANServerList;
import net.lax1dude.eaglercraft.sp.relay.RelayManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.resources.I18n;

public class ServerSelectionList extends GuiListExtended {
	private final GuiMultiplayer owner;
	private final List<ServerListEntryNormal> serverListInternet = Lists.<ServerListEntryNormal>newArrayList();
	private int selectedSlotIndex = -1;
	private final LanEntry lanEntry = new LanEntry();
	private final InfoEntry infoEntry = new InfoEntry();

	/** A shared world advertised by a relay. Drawn by {@link #func_192637_a}. */
	public class LanEntry implements GuiListExtended.IGuiListEntry {
		private long lastClickTime;

		public void func_192633_a(int a, int b, int c, float d) {
		}

		public void func_192634_a(int a, int b, int c, int d, int e, int f, int g, boolean h, float i) {
		}

		public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX,
				int relativeY) {
			ServerSelectionList.this.owner.selectServer(slotIndex);
			if (Minecraft.getSystemTime() - this.lastClickTime < 250L) {
				ServerSelectionList.this.owner.connectToSelected();
			}
			this.lastClickTime = Minecraft.getSystemTime();
			return false;
		}

		public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY) {
		}
	}

	/** The "scanning for games" / "no relays" row at the end of the list. */
	public class InfoEntry implements GuiListExtended.IGuiListEntry {
		public void func_192633_a(int a, int b, int c, float d) {
		}

		public void func_192634_a(int a, int b, int c, int d, int e, int f, int g, boolean h, float i) {
		}

		public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX,
				int relativeY) {
			return false;
		}

		public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY) {
		}
	}

	public ServerSelectionList(GuiMultiplayer ownerIn, Minecraft mcIn, int widthIn, int heightIn, int topIn,
			int bottomIn, int slotHeightIn) {
		super(mcIn, widthIn, heightIn, topIn, bottomIn, slotHeightIn);
		this.owner = ownerIn;
	}

	/**
	 * Gets the IGuiListEntry object for the given index
	 */
	public GuiListExtended.IGuiListEntry getListEntry(int index) {
		if (index < this.getOrigSize()) {
			return (GuiListExtended.IGuiListEntry) this.serverListInternet.get(index);
		}
		if (index < this.getOrigSize() + lanCount()) {
			return this.lanEntry;
		}
		return this.infoEntry;
	}

	private static int lanCount() {
		LANServerList list = GuiMultiplayer.getLanServerList();
		return list == null ? 0 : list.countServers();
	}

	protected int getOrigSize() {
		return this.serverListInternet.size();
	}

	protected int getSize() {
		int size = this.getOrigSize() + lanCount();
		return LANServerController.supported() ? size + 1 : size;
	}

	public void setSelectedSlotIndex(int selectedSlotIndexIn) {
		this.selectedSlotIndex = selectedSlotIndexIn;
	}

	/**
	 * Returns true if the element passed in is currently selected
	 */
	protected boolean isSelected(int slotIndex) {
		return slotIndex == this.selectedSlotIndex;
	}

	public int getSelected() {
		return this.selectedSlotIndex;
	}

	public void updateOnlineServers(ServerList p_148195_1_) {
		this.serverListInternet.clear();

		for (int i = 0; i < p_148195_1_.countServers(); ++i) {
			this.serverListInternet.add(new ServerListEntryNormal(this.owner, p_148195_1_.getServerData(i)));
		}
	}

	protected int getScrollBarX() {
		return super.getScrollBarX() + 30;
	}

	/**
	 * Gets the width of the list
	 */
	public int getListWidth() {
		return super.getListWidth() + 85;
	}

	protected void func_192637_a(int slot, int xPos, int yPos, int height, int mouseX, int mouseY, float partial) {
		if (slot < this.getOrigSize()) {
			super.func_192637_a(slot, xPos, yPos, height, mouseX, mouseY, partial);
		} else if (slot < this.getOrigSize() + lanCount()) {
			this.drawLanServer(slot, xPos, yPos);
		} else if (slot < this.getSize()) {
			this.drawScanRow(yPos);
		}
	}

	private void drawLanServer(int slot, int x, int y) {
		LANServerList.LanServer server = GuiMultiplayer.getLanServerList().getServer(slot - this.getOrigSize());
		this.owner.drawString(this.owner.fontRendererObj, I18n.format("lanServer.title"), x + 2, y + 1, 16777215);
		this.owner.drawString(this.owner.fontRendererObj, server.getLanServerMotd(), x + 2, y + 12, 8421504);
		if (this.owner.mc.gameSettings.hideServerAddress) {
			this.owner.drawString(this.owner.fontRendererObj, I18n.format("selectServer.hiddenAddress"), x + 2,
					y + 12 + 11, 3158064);
		} else {
			this.owner.drawString(this.owner.fontRendererObj, server.getLanServerCode(), x + 2, y + 12 + 11,
					0x558822);
		}
	}

	private void drawScanRow(int y) {
		if (RelayManager.relayManager.count() == 0) {
			this.owner.drawCenteredString(this.owner.fontRendererObj, I18n.format("noRelay.noRelay1"),
					this.owner.width / 2, y + 6, 16777215);
			this.owner.drawCenteredString(this.owner.fontRendererObj, I18n.format("noRelay.noRelay2"),
					this.owner.width / 2, y + 18, 0xFFAAAAAA);
		} else {
			this.owner.drawCenteredString(this.owner.fontRendererObj, I18n.format("lanServer.scanning"),
					this.owner.width / 2, y + 6, 16777215);
			String dots;
			switch (this.owner.ticksOpened / 3 % 4) {
			case 1:
			case 3:
				dots = "o O o";
				break;
			case 2:
				dots = "o o O";
				break;
			case 0:
			default:
				dots = "O o o";
				break;
			}
			this.owner.drawCenteredString(this.owner.fontRendererObj, dots, this.owner.width / 2, y + 18, 8421504);
		}
	}
}
