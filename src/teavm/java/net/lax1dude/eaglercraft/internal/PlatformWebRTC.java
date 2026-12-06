package net.lax1dude.eaglercraft.internal;

import java.util.Collections;
import java.util.List;

import net.lax1dude.eaglercraft.sp.lan.LANPeerEvent;

public class PlatformWebRTC {

	public static boolean supported() {
		return false;
	}

	public static void startRTCLANClient() {
	}

	public static void clientLANCloseConnection() {
	}

	public static void clientLANSendPacket(byte[] packet) {
	}

	public static byte[] clientLANReadPacket() {
		return null;
	}

	public static int clientLANAvailable() {
		return 0;
	}

	public static void clientLANSetICEServersAndConnect(String[] servers) {
	}

	public static void clearLANClientState() {
	}

	public static String clientLANAwaitICECandidate() {
		return null;
	}

	public static String clientLANAwaitDescription() {
		return null;
	}

	public static boolean clientLANAwaitChannel() {
		return false;
	}

	public static boolean clientLANClosed() {
		return true;
	}

	public static void clientLANSetICECandidate(String candidate) {
	}

	public static void clientLANSetDescription(String description) {
	}

	public static void startRTCLANServer() {
	}

	public static void serverLANInitializeServer(String[] servers) {
	}

	public static void serverLANCloseServer() {
	}

	public static void serverLANCreatePeer(String peer) {
	}

	public static LANPeerEvent serverLANGetEvent(String peer) {
		return null;
	}

	public static List<LANPeerEvent> serverLANGetAllEvent(String peer) {
		return Collections.emptyList();
	}

	public static void serverLANWritePacket(String peer, byte[] packet) {
	}

	public static void serverLANPeerICECandidates(String peer, String candidates) {
	}

	public static void serverLANPeerDescription(String peer, String description) {
	}

	public static void serverLANPeerMapIPC(String peer, String channel) {
	}

	public static void serverLANDisconnectPeer(String peer) {
	}

	public static int countPeers() {
		return 0;
	}
}
