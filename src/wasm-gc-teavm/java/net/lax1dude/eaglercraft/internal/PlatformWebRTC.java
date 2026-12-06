package net.lax1dude.eaglercraft.internal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.teavm.interop.Import;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSString;
import org.teavm.jso.typedarrays.Uint8Array;

import net.lax1dude.eaglercraft.internal.buffer.MemoryStack;
import net.lax1dude.eaglercraft.internal.buffer.WASMGCDirectArrayConverter;
import net.lax1dude.eaglercraft.internal.wasm_gc_teavm.BetterJSStringConverter;
import net.lax1dude.eaglercraft.sp.lan.LANPeerEvent;

public class PlatformWebRTC {

	private static final int EVENT_ICE = 0;
	private static final int EVENT_DESCRIPTION = 1;
	private static final int EVENT_OPEN = 2;
	private static final int EVENT_PACKET = 3;
	private static final int EVENT_CLOSE = 4;
	private static final Map<String, LANPeer> peers = new HashMap<>();

	private interface JSEvent extends JSObject {
		@JSProperty
		int getType();

		@JSProperty
		<T> T getData();
	}

	private interface JSPeer extends JSObject {
		int countAvailableEvents();

		JSEvent nextEvent();

		void writePacket(Uint8Array bytes);

		void handleRemoteICECandidates(JSString candidates);

		void handleRemoteDescription(JSString description);

		void mapIPC(JSString channel);

		void disconnect();
	}

	private static final class LANPeer {
		final JSPeer peer;

		LANPeer(JSPeer peer) {
			this.peer = peer;
		}

		LANPeerEvent readEvent() {
			JSEvent event = peer.nextEvent();
			if (event == null) {
				return null;
			}
			switch (event.getType()) {
			case EVENT_ICE:
				return new LANPeerEvent.ICECandidate(
						BetterJSStringConverter.stringFromJS(event.getData()));
			case EVENT_DESCRIPTION:
				return new LANPeerEvent.Description(
						BetterJSStringConverter.stringFromJS(event.getData()));
			case EVENT_OPEN:
				return new LANPeerEvent.DataChannelOpen();
			case EVENT_PACKET:
				return new LANPeerEvent.Packet(WASMGCDirectArrayConverter
						.externU8ArrayToByteArray((Uint8Array) event.getData()));
			case EVENT_CLOSE:
				return new LANPeerEvent.Disconnected();
			default:
				throw new IllegalStateException("Unknown WebRTC peer event: " + event.getType());
			}
		}

		void write(byte[] data) {
			MemoryStack.push();
			try {
				peer.writePacket(WASMGCDirectArrayConverter.byteArrayToStackU8Array(data));
			} finally {
				MemoryStack.pop();
			}
		}
	}

	@Import(module = "platformWebRTC", name = "supported")
	public static native boolean supported();

	public static void startRTCLANClient() {
	}

	@Import(module = "platformWebRTC", name = "clientLANCloseConnection")
	public static native void clientLANCloseConnection();

	public static void clientLANSendPacket(byte[] packet) {
		MemoryStack.push();
		try {
			clientLANSendPacket0(WASMGCDirectArrayConverter.byteArrayToStackU8Array(packet));
		} finally {
			MemoryStack.pop();
		}
	}

	@Import(module = "platformWebRTC", name = "clientLANSendPacket")
	private static native void clientLANSendPacket0(Uint8Array packet);

	@Import(module = "platformWebRTC", name = "clientLANReadPacket")
	private static native Uint8Array clientLANReadPacket0();

	public static byte[] clientLANReadPacket() {
		Uint8Array packet = clientLANReadPacket0();
		return packet == null ? null : WASMGCDirectArrayConverter.externU8ArrayToByteArray(packet);
	}

	@Import(module = "platformWebRTC", name = "clientLANAvailable")
	public static native int clientLANAvailable();

	public static void clientLANSetICEServersAndConnect(String[] servers) {
		clientLANSetICEServersAndConnect0(BetterJSStringConverter.stringArrayToJS(servers));
	}

	@Import(module = "platformWebRTC", name = "clientLANSetICEServersAndConnect")
	private static native void clientLANSetICEServersAndConnect0(JSArray<JSString> servers);

	@Import(module = "platformWebRTC", name = "clearLANClientState")
	public static native void clearLANClientState();

	@Import(module = "platformWebRTC", name = "clientLANAwaitICECandidate")
	private static native JSString clientLANAwaitICECandidate0();

	public static String clientLANAwaitICECandidate() {
		return BetterJSStringConverter.stringFromJS(clientLANAwaitICECandidate0());
	}

	@Import(module = "platformWebRTC", name = "clientLANAwaitDescription")
	private static native JSString clientLANAwaitDescription0();

	public static String clientLANAwaitDescription() {
		return BetterJSStringConverter.stringFromJS(clientLANAwaitDescription0());
	}

	@Import(module = "platformWebRTC", name = "clientLANAwaitChannel")
	public static native boolean clientLANAwaitChannel();

	@Import(module = "platformWebRTC", name = "clientLANClosed")
	public static native boolean clientLANClosed();

	public static void clientLANSetICECandidate(String candidate) {
		clientLANSetICECandidate0(BetterJSStringConverter.stringToJS(candidate));
	}

	@Import(module = "platformWebRTC", name = "clientLANSetICECandidate")
	private static native void clientLANSetICECandidate0(JSString candidate);

	public static void clientLANSetDescription(String description) {
		clientLANSetDescription0(BetterJSStringConverter.stringToJS(description));
	}

	@Import(module = "platformWebRTC", name = "clientLANSetDescription")
	private static native void clientLANSetDescription0(JSString description);

	public static void startRTCLANServer() {
	}

	public static void serverLANInitializeServer(String[] servers) {
		serverLANInitializeServer0(BetterJSStringConverter.stringArrayToJS(servers));
	}

	@Import(module = "platformWebRTC", name = "serverLANInitializeServer")
	private static native void serverLANInitializeServer0(JSArray<JSString> servers);

	public static void serverLANCloseServer() {
		peers.clear();
		serverLANCloseServer0();
	}

	@Import(module = "platformWebRTC", name = "serverLANCloseServer")
	private static native void serverLANCloseServer0();

	public static void serverLANCreatePeer(String peerId) {
		JSPeer peer = serverLANCreatePeer0(BetterJSStringConverter.stringToJS(peerId));
		if (peer != null) {
			peers.put(peerId, new LANPeer(peer));
		}
	}

	@Import(module = "platformWebRTC", name = "serverLANCreatePeer")
	private static native JSPeer serverLANCreatePeer0(JSString peerId);

	public static LANPeerEvent serverLANGetEvent(String peerId) {
		LANPeer peer = peers.get(peerId);
		return peer == null ? null : peer.readEvent();
	}

	public static List<LANPeerEvent> serverLANGetAllEvent(String peerId) {
		LANPeer peer = peers.get(peerId);
		if (peer == null) {
			return null;
		}
		int count = peer.peer.countAvailableEvents();
		if (count <= 0) {
			return null;
		}
		List<LANPeerEvent> events = new ArrayList<>(count);
		for (int i = 0; i < count; ++i) {
			events.add(peer.readEvent());
		}
		return events;
	}

	public static void serverLANWritePacket(String peerId, byte[] packet) {
		LANPeer peer = peers.get(peerId);
		if (peer != null) {
			peer.write(packet);
		}
	}

	public static void serverLANPeerICECandidates(String peerId, String candidates) {
		LANPeer peer = peers.get(peerId);
		if (peer != null) {
			peer.peer.handleRemoteICECandidates(BetterJSStringConverter.stringToJS(candidates));
		}
	}

	public static void serverLANPeerDescription(String peerId, String description) {
		LANPeer peer = peers.get(peerId);
		if (peer != null) {
			peer.peer.handleRemoteDescription(BetterJSStringConverter.stringToJS(description));
		}
	}

	public static void serverLANPeerMapIPC(String peerId, String channel) {
		LANPeer peer = peers.get(peerId);
		if (peer != null) {
			peer.peer.mapIPC(BetterJSStringConverter.stringToJS(channel));
		}
	}

	public static void serverLANDisconnectPeer(String peerId) {
		LANPeer peer = peers.remove(peerId);
		if (peer != null) {
			peer.peer.disconnect();
		}
	}

	public static int countPeers() {
		return peers.size();
	}
}
