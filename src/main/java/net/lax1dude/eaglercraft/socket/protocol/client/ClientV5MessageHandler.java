package net.lax1dude.eaglercraft.socket.protocol.client;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.lax1dude.eaglercraft.EaglercraftUUID;
import net.lax1dude.eaglercraft.profile.SkinModel;
import net.lax1dude.eaglercraft.socket.protocol.pkt.server.SPacketClientStateFlagV5EAG;
import net.lax1dude.eaglercraft.socket.protocol.pkt.server.SPacketDisplayWebViewBlobV5EAG;
import net.lax1dude.eaglercraft.socket.protocol.pkt.server.SPacketDisplayWebViewURLV5EAG;
import net.lax1dude.eaglercraft.socket.protocol.pkt.server.SPacketOtherCapeCustomV5EAG;
import net.lax1dude.eaglercraft.socket.protocol.pkt.server.SPacketOtherCapePresetV5EAG;
import net.lax1dude.eaglercraft.socket.protocol.pkt.server.SPacketOtherSkinCustomV5EAG;
import net.lax1dude.eaglercraft.socket.protocol.pkt.server.SPacketOtherSkinPresetV5EAG;
import net.lax1dude.eaglercraft.socket.protocol.pkt.server.SPacketOtherTexturesV5EAG;
import net.lax1dude.eaglercraft.socket.protocol.util.SkinPacketVersionCache;
import net.lax1dude.eaglercraft.webview.GuiScreenPhishingWarning;
import net.lax1dude.eaglercraft.webview.GuiScreenRecieveServerInfo;
import net.lax1dude.eaglercraft.webview.GuiScreenRequestDisplay;
import net.lax1dude.eaglercraft.webview.GuiScreenServerInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.network.NetHandlerPlayClient;

/**
 * Eagler V5 client handler. Everything that did not change since V4 is inherited,
 * skin and cape responses are matched to their requests by request ID.
 */
public class ClientV5MessageHandler extends ClientV4MessageHandler {

	private static final Logger logger = LogManager.getLogger("ClientV5MessageHandler");

	public ClientV5MessageHandler(NetHandlerPlayClient netHandler) {
		super(netHandler);
	}

	private SkinModel resolveModel(EaglercraftUUID uuid, int rawModelId) {
		SkinModel modelId;
		if (rawModelId == 0xFF) {
			modelId = this.netHandler.getSkinCache().getRequestedSkinType(uuid);
		} else {
			modelId = SkinModel.getModelFromId(rawModelId & 0x7F);
			if ((rawModelId & 0x80) != 0 && modelId.sanitize) {
				modelId = SkinModel.STEVE;
			}
		}
		if (modelId.highPoly != null) {
			modelId = SkinModel.STEVE;
		}
		return modelId;
	}

	public void handleServer(SPacketOtherSkinPresetV5EAG packet) {
		EaglercraftUUID uuid = netHandler.getSkinCache().takeV5Request(packet.requestId);
		if (uuid != null) {
			netHandler.getSkinCache().cacheSkinPreset(uuid, packet.presetSkin);
		}
	}

	public void handleServer(SPacketOtherSkinCustomV5EAG packet) {
		EaglercraftUUID uuid = netHandler.getSkinCache().takeV5Request(packet.requestId);
		if (uuid != null) {
			netHandler.getSkinCache().cacheSkinCustom(uuid, SkinPacketVersionCache.convertToV3Raw(packet.customSkin),
					resolveModel(uuid, packet.modelID));
		}
	}

	public void handleServer(SPacketOtherCapePresetV5EAG packet) {
		EaglercraftUUID uuid = netHandler.getCapeCache().takeV5Request(packet.requestId);
		if (uuid != null) {
			netHandler.getCapeCache().cacheCapePreset(uuid, packet.presetCape);
		}
	}

	public void handleServer(SPacketOtherCapeCustomV5EAG packet) {
		EaglercraftUUID uuid = netHandler.getCapeCache().takeV5Request(packet.requestId);
		if (uuid != null) {
			netHandler.getCapeCache().cacheCapeCustom(uuid, packet.customCape);
		}
	}

	public void handleServer(SPacketOtherTexturesV5EAG packet) {
		// the client only requests skins and capes separately, so combined responses are never expected
		logger.warn("Ignoring unexpected combined textures response (request {})", packet.requestId);
	}

	public void handleServer(SPacketClientStateFlagV5EAG packet) {
		StateFlags.setFlag(netHandler, new EaglercraftUUID(packet.uuidMost, packet.uuidLeast), packet.state);
	}

	public void handleServer(SPacketDisplayWebViewURLV5EAG packet) {
		if (netHandler.allowedDisplayWebview && !netHandler.allowedDisplayWebviewYes) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		GuiScreen screen = GuiScreenServerInfo.createForDisplayRequest(mc.currentScreen, packet.flags,
				packet.embedTitle, packet.embedURL);
		showDisplayRequest(mc, screen);
	}

	public void handleServer(SPacketDisplayWebViewBlobV5EAG packet) {
		if (netHandler.allowedDisplayWebview && !netHandler.allowedDisplayWebviewYes) {
			return;
		}
		Minecraft mc = Minecraft.getMinecraft();
		GuiScreen screen = new GuiScreenRecieveServerInfo(mc.currentScreen, packet.embedHash,
				(parent, blob, permissionsOriginUUID) -> {
					return GuiScreenServerInfo.createForDisplayRequest(parent, packet.flags, packet.embedTitle, blob,
							permissionsOriginUUID);
				});
		showDisplayRequest(mc, screen);
	}

	private void showDisplayRequest(Minecraft mc, GuiScreen screen) {
		if (!mc.gameSettings.hasHiddenPhishWarning && !GuiScreenPhishingWarning.hasShownMessage) {
			screen = new GuiScreenPhishingWarning(screen);
		}
		if (!netHandler.allowedDisplayWebview) {
			mc.displayGuiScreen(new GuiScreenRequestDisplay(screen, mc.currentScreen, netHandler));
		} else {
			mc.displayGuiScreen(screen);
		}
	}

}
