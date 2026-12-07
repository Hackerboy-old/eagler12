package net.lax1dude.eaglercraft.sp.lan;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.EagUtils;
import net.lax1dude.eaglercraft.internal.PlatformWebRTC;
import net.lax1dude.eaglercraft.sp.SingleplayerServerController;
import net.lax1dude.eaglercraft.sp.relay.RelayManager;
import net.lax1dude.eaglercraft.sp.relay.RelaySocket;
import net.lax1dude.eaglercraft.sp.relay.pkt.RelayPacket;

public final class LANServerController {

	public static final List<String> currentICEServers = new ArrayList<>();
	private static final Map<String, LANClientPeer> clients = new LinkedHashMap<>();
	private static RelaySocket relaySocket;
	private static String currentCode;

	private LANServerController() {
	}

	public static String shareToLAN(Consumer<String> progress, String worldName, boolean hidden) {
		closeLAN();
		if (!supported()) {
			return null;
		}
		PlatformWebRTC.startRTCLANServer();
		String relayCode = worldName + (hidden ? ";1" : ";0");
		RelaySocket socket = RelayManager.relayManager.getWorkingRelay(progress, 0x01, relayCode);
		if (socket == null) {
			return null;
		}
		relaySocket = socket;
		currentCode = socket.getHandshakeCode();
		if (currentCode == null || currentCode.isEmpty()) {
			closeLAN();
			return null;
		}
		long start = EagRuntime.steadyTimeMillis();
		while (!socket.isClosed() && !socket.isFailed()
				&& EagRuntime.steadyTimeMillis() - start < 2500L) {
			socket.update();
			RelayPacket packet = socket.readPacket();
			if (packet instanceof RelayPacket.IceServers) {
				currentICEServers.clear();
				for (RelayPacket.IceServer server : ((RelayPacket.IceServers) packet).servers) {
					currentICEServers.add(server.toIceString());
				}
				PlatformWebRTC.serverLANInitializeServer(
						currentICEServers.toArray(new String[currentICEServers.size()]));
				return currentCode;
			}
			if (packet != null) {
				closeLAN();
				return null;
			}
			EagUtils.sleep(20);
		}
		closeLAN();
		return null;
	}

	public static String getCurrentURI() {
		return relaySocket == null ? "<disconnected>" : relaySocket.getURI();
	}

	public static String getCurrentCode() {
		return currentCode == null ? "<undefined>" : currentCode;
	}

	public static boolean isLANOpen() {
		return relaySocket != null && !relaySocket.isClosed();
	}

	public static boolean isHostingLAN() {
		return isLANOpen() || PlatformWebRTC.countPeers() > 0;
	}

	public static boolean hasPeers() {
		return PlatformWebRTC.countPeers() > 0;
	}

	public static boolean supported() {
		return PlatformWebRTC.supported();
	}

	public static void closeLANNoKick() {
		if (relaySocket != null) {
			relaySocket.close();
			relaySocket = null;
		}
		currentCode = null;
		currentICEServers.clear();
	}

	public static void cleanupLAN() {
		for (LANClientPeer client : clients.values()) {
			client.disconnect();
		}
		clients.clear();
	}

	public static void closeLAN() {
		closeLANNoKick();
		cleanupLAN();
		PlatformWebRTC.serverLANCloseServer();
	}

	static void writeSignal(String peer, String data, boolean description) {
		if (relaySocket != null) {
			relaySocket.writePacket(description ? RelayPacket.description(peer, data)
					: RelayPacket.iceCandidate(peer, data));
		}
	}

	public static void updateLANServer() {
		if (relaySocket != null) {
			relaySocket.update();
			RelayPacket packet;
			while ((packet = relaySocket.readPacket()) != null) {
				if (packet instanceof RelayPacket.NewClient) {
					String clientId = ((RelayPacket.NewClient) packet).clientId;
					if (SingleplayerServerController.isChannelNameAllowed(clientId)
							&& !clients.containsKey(clientId)) {
						clients.put(clientId, new LANClientPeer(clientId));
					} else {
						relaySocket.close();
					}
				} else if (packet instanceof RelayPacket.Signal) {
					RelayPacket.Signal signal = (RelayPacket.Signal) packet;
					LANClientPeer peer = clients.get(signal.peerId);
					if (peer != null) {
						if (packet.packetId() == 0x03) {
							peer.handleCandidates(signal.data);
						} else {
							peer.handleDescription(signal.data);
						}
					}
				} else if (packet instanceof RelayPacket.ClientStatus) {
					RelayPacket.ClientStatus status = (RelayPacket.ClientStatus) packet;
					LANClientPeer peer = clients.get(status.clientId);
					if (peer != null) {
						if (packet.packetId() == 0x05) {
							peer.handleSuccess();
						} else {
							peer.disconnect();
						}
					}
				} else if (!(packet instanceof RelayPacket.Error)) {
					relaySocket.close();
				}
			}
			if (relaySocket.isClosed()) {
				relaySocket = null;
				currentCode = null;
			}
		}
		Iterator<LANClientPeer> iterator = clients.values().iterator();
		while (iterator.hasNext()) {
			LANClientPeer peer = iterator.next();
			peer.update();
			if (peer.isDead()) {
				iterator.remove();
			}
		}
	}

	public static void handleChannelClosed(String channel) {
		LANClientPeer peer = clients.get(channel);
		if (peer != null) {
			peer.disconnect();
			clients.remove(channel);
		}
	}
}
