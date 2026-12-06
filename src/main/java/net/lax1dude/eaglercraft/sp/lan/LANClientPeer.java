package net.lax1dude.eaglercraft.sp.lan;

import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.internal.PlatformWebRTC;
import net.lax1dude.eaglercraft.sp.SingleplayerServerController;
import net.lax1dude.eaglercraft.sp.relay.pkt.RelayPacket;

final class LANClientPeer {

	private static final int WAIT_DESCRIPTION = 0;
	private static final int REMOTE_DESCRIPTION = 1;
	private static final int SENT_DESCRIPTION = 2;
	private static final int WAIT_CANDIDATE = 3;
	private static final int SENT_CANDIDATE = 4;
	private static final int WAIT_SUCCESS = 5;
	private static final int CONNECTED = 6;

	final String clientId;
	private int state = WAIT_DESCRIPTION;
	private final long startTime = EagRuntime.steadyTimeMillis();
	private String localCandidates;
	private boolean localChannelOpen;
	private boolean dead;
	private List<byte[]> bufferedPackets;

	LANClientPeer(String clientId) {
		this.clientId = clientId;
		PlatformWebRTC.serverLANCreatePeer(clientId);
	}

	void handleDescription(String description) {
		if (state != WAIT_DESCRIPTION) {
			disconnect();
			return;
		}
		PlatformWebRTC.serverLANPeerDescription(clientId, description);
		state = REMOTE_DESCRIPTION;
	}

	void handleCandidates(String candidates) {
		if (state != SENT_DESCRIPTION) {
			disconnect();
			return;
		}
		PlatformWebRTC.serverLANPeerICECandidates(clientId, candidates);
		if (localCandidates != null) {
			LANServerController.writeSignal(clientId, localCandidates, false);
			localCandidates = null;
			state = SENT_CANDIDATE;
		} else {
			state = WAIT_CANDIDATE;
		}
	}

	void handleSuccess() {
		if (state == SENT_CANDIDATE) {
			if (localChannelOpen) {
				openChannel();
			} else {
				state = WAIT_SUCCESS;
			}
		} else if (state != CONNECTED) {
			disconnect();
		}
	}

	void update() {
		if (dead) {
			return;
		}
		if (state != CONNECTED && EagRuntime.steadyTimeMillis() - startTime > 13000L) {
			disconnect();
			return;
		}
		List<LANPeerEvent> events = PlatformWebRTC.serverLANGetAllEvent(clientId);
		if (events == null) {
			return;
		}
		for (LANPeerEvent event : events) {
			if (event instanceof LANPeerEvent.Disconnected) {
				disconnect();
				return;
			}
			if (event instanceof LANPeerEvent.ICECandidate) {
				String candidates = ((LANPeerEvent.ICECandidate) event).candidates;
				if (state == SENT_DESCRIPTION) {
					localCandidates = candidates;
				} else if (state == WAIT_CANDIDATE) {
					LANServerController.writeSignal(clientId, candidates, false);
					state = SENT_CANDIDATE;
				}
			} else if (event instanceof LANPeerEvent.Description) {
				if (state != REMOTE_DESCRIPTION) {
					disconnect();
					return;
				}
				LANServerController.writeSignal(clientId,
						((LANPeerEvent.Description) event).description, true);
				state = SENT_DESCRIPTION;
			} else if (event instanceof LANPeerEvent.DataChannelOpen) {
				localChannelOpen = true;
				if (state == WAIT_SUCCESS) {
					openChannel();
				}
			} else if (event instanceof LANPeerEvent.Packet) {
				if (state == CONNECTED) {
					SingleplayerServerController.forwardLANPacket(clientId,
							((LANPeerEvent.Packet) event).data);
				} else {
					if (bufferedPackets == null) {
						bufferedPackets = new ArrayList<>();
					}
					bufferedPackets.add(((LANPeerEvent.Packet) event).data);
				}
			}
		}
	}

	private void openChannel() {
		SingleplayerServerController.openPlayerChannel(clientId);
		PlatformWebRTC.serverLANPeerMapIPC(clientId, clientId);
		if (bufferedPackets != null) {
			for (byte[] packet : bufferedPackets) {
				SingleplayerServerController.forwardLANPacket(clientId, packet);
			}
			bufferedPackets = null;
		}
		state = CONNECTED;
	}

	void disconnect() {
		if (dead) {
			return;
		}
		dead = true;
		if (state == CONNECTED) {
			SingleplayerServerController.closePlayerChannel(clientId);
		}
		PlatformWebRTC.serverLANDisconnectPeer(clientId);
	}

	boolean isDead() {
		return dead;
	}
}
