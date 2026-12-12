package net.lax1dude.eaglercraft.socket.protocol.client;

import net.lax1dude.eaglercraft.EaglercraftUUID;

/**
 * Client state flags that a V5 server can set
 */
public class StateFlags {

	public static final EaglercraftUUID EAGLER_PLAYER_FLAG_PRESENT = new EaglercraftUUID(0x55F63601694140D9L,
			0xB77BCE7B99A62E52L);

	public static final EaglercraftUUID DISABLE_SKIN_URL_LOOKUP = new EaglercraftUUID(0xC41D641BE2DA4094L,
			0xB1B2DFF2E9D08180L);

	public static final EaglercraftUUID SET_MAX_MULTI_PACKET = new EaglercraftUUID(0x877BC5F5A2154DDBL,
			0xB493BE790A763E90L);

	/** Every real player on the server is an eagler player, unless their profile says otherwise */
	public static volatile boolean eaglerPlayerFlag = false;

	public static volatile boolean eaglerPlayerFlagSupervisor = false;

	/** Skin URLs in profiles must not be looked up through the server */
	public static volatile boolean disableSkinURLLookup = false;

	public static void setFlag(net.minecraft.client.network.NetHandlerPlayClient handler, EaglercraftUUID flag,
			int value) {
		if (flag.equals(EAGLER_PLAYER_FLAG_PRESENT)) {
			eaglerPlayerFlag = (value & 1) != 0;
			eaglerPlayerFlagSupervisor = (value & 2) != 0;
		} else if (flag.equals(DISABLE_SKIN_URL_LOOKUP)) {
			disableSkinURLLookup = value != 0;
		} else if (flag.equals(SET_MAX_MULTI_PACKET)) {
			GameProtocolMessageController controller = handler.getEaglerMessageController();
			if (controller != null) {
				controller.setMaxMultiPacket(Math.max(1, value));
			}
		}
	}

	public static void reset() {
		eaglerPlayerFlag = false;
		eaglerPlayerFlagSupervisor = false;
		disableSkinURLLookup = false;
	}

}
