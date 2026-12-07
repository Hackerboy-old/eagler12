package net.lax1dude.eaglercraft.sp.gui;

import java.io.IOException;

import net.lax1dude.eaglercraft.EaglercraftVersion;
import net.lax1dude.eaglercraft.profile.EaglerProfile;
import net.lax1dude.eaglercraft.socket.ConnectionHandshake;
import net.lax1dude.eaglercraft.sp.lan.LANClientNetworkManager;
import net.lax1dude.eaglercraft.sp.socket.NetHandlerSingleplayerLogin;
import net.lax1dude.eaglercraft.internal.PlatformWebRTC;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.EnumConnectionState;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.login.client.CPacketLoginStart;
import net.minecraft.util.text.TextComponentString;

public class GuiScreenLANConnecting extends GuiScreen {

	private final GuiScreen parent;
	private final String code;
	private NetworkManager networkManager;
	private boolean started;
	private boolean completed;

	private final net.lax1dude.eaglercraft.sp.relay.RelayServer relay;

	public GuiScreenLANConnecting(GuiScreen parent, String code) {
		this(parent, code, null);
	}

	public GuiScreenLANConnecting(GuiScreen parent, String code, net.lax1dude.eaglercraft.sp.relay.RelayServer relay) {
		this.parent = parent;
		this.code = code;
		this.relay = relay;
	}

	@Override
	public void updateScreen() {
		if (!started) {
			started = true;
			PlatformWebRTC.startRTCLANClient();
			mc.loadingScreen.eaglerShow(I18n.format("lanServer.pleaseWait"), code);
			networkManager = relay != null ? LANClientNetworkManager.connectToWorld(code, relay)
					: LANClientNetworkManager.connectToWorld(code);
			if (networkManager == null) {
				mc.getSession().reset();
				mc.displayGuiScreen(new GuiDisconnected(parent, "connect.failed",
						new TextComponentString(I18n.format("eaglercraft.noRelay.worldFail").replace("$code$", code))));
				return;
			}
			mc.clearTitles();
			networkManager.setConnectionState(EnumConnectionState.LOGIN);
			networkManager.setNetHandler(new NetHandlerSingleplayerLogin(networkManager, mc, parent));
			networkManager.sendPacket(new CPacketLoginStart(mc.getSession().getProfile(),
					EaglerProfile.getSkinPacket(3), EaglerProfile.getCapePacket(),
					ConnectionHandshake.getSPHandshakeProtocolData(), EaglercraftVersion.clientBrandUUID));
			completed = true;
		}
		if (networkManager != null && networkManager.isChannelOpen()) {
			try {
				networkManager.processReceivedPackets();
			} catch (IOException ignored) {
			}
		} else if (networkManager != null && networkManager.checkDisconnected()) {
			mc.getSession().reset();
			if (mc.currentScreen == this) {
				mc.displayGuiScreen(new GuiDisconnected(parent, "connect.failed",
						new TextComponentString(I18n.format("eaglercraft.noRelay.worldFail").replace("$code$", code))));
			}
		}
	}

	@Override
	public void initGui() {
		buttonList.clear();
		buttonList.add(new net.minecraft.client.gui.GuiButton(0, width / 2 - 100, height / 2 + 20,
				I18n.format("gui.cancel")));
	}

	@Override
	protected void actionPerformed(net.minecraft.client.gui.GuiButton button) {
		if (button.id == 0) {
			if (networkManager != null) {
				networkManager.closeChannel(new TextComponentString("Aborted"));
			}
			mc.displayGuiScreen(parent);
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawDefaultBackground();
		drawCenteredString(fontRendererObj, I18n.format(completed ? "connect.authorizing" : "lanServer.pleaseWait"),
				width / 2, height / 2 - 24, 0xFFFFFF);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

}
