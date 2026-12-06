package net.lax1dude.eaglercraft.internal;

import net.lax1dude.eaglercraft.EaglercraftUUID;
import net.lax1dude.eaglercraft.voice.EnumVoiceChannelReadyState;

public class PlatformVoiceClient {

	public static void initialize() {
	}

	public static boolean isSupported() {
		return false;
	}

	public static void setICEServers(String[] servers) {
	}

	public static void activateVoice(boolean talk) {
	}

	public static void initializeDevices() {
	}

	public static void tickVoiceClient() {
	}

	public static void setMicVolume(float volume) {
	}

	public static void setVoiceListenVolume(float volume) {
	}

	public static EnumVoiceChannelReadyState getReadyState() {
		return EnumVoiceChannelReadyState.NONE;
	}

	public static void signalConnect(EaglercraftUUID peer, boolean offer) {
	}

	public static void signalDescription(EaglercraftUUID peer, String description) {
	}

	public static void signalDisconnect(EaglercraftUUID peer, boolean quiet) {
	}

	public static void makePeerGlobal(EaglercraftUUID peer) {
	}

	public static void makePeerProximity(EaglercraftUUID peer) {
	}

	public static void setVoiceProximity(int proximity) {
	}

	public static void updateVoicePosition(EaglercraftUUID peer, double x, double y, double z) {
	}

	public static void mutePeer(EaglercraftUUID peer, boolean muted) {
	}

	public static void signalICECandidate(EaglercraftUUID peer, String candidate) {
	}

	public static void release() {
	}
}
