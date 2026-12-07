package net.lax1dude.eaglercraft.sp.relay;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.internal.EnumEaglerConnectionState;
import net.lax1dude.eaglercraft.internal.IWebSocketClient;
import net.lax1dude.eaglercraft.internal.IWebSocketFrame;
import net.lax1dude.eaglercraft.internal.PlatformNetworking;
import net.lax1dude.eaglercraft.sp.relay.pkt.RelayPacket;

/** Asks a relay (handshake type 0x04) for the list of shared worlds visible to this client. */
public class RelayWorldsQuery {

	private final IWebSocketClient sock;
	private boolean failed;
	private boolean hasSentHandshake;
	private boolean hasRecievedAnyData;
	private final long openedAt;
	private List<String[]> worlds = new ArrayList<>();

	public RelayWorldsQuery(String uri) {
		IWebSocketClient s;
		openedAt = EagRuntime.steadyTimeMillis();
		try {
			s = PlatformNetworking.openWebSocketUnsafe(uri);
			s.setEnableStringFrames(false);
		} catch (Throwable t) {
			sock = null;
			failed = true;
			return;
		}
		sock = s;
	}

	public void update() {
		if (sock == null) {
			return;
		}
		List<IWebSocketFrame> frames = sock.getNextBinaryFrames();
		if (frames != null) {
			for (int i = 0, l = frames.size(); i < l; ++i) {
				hasRecievedAnyData = true;
				byte[] arr = frames.get(i).getByteArray();
				if (arr.length == 2 && arr[0] == (byte) 0xFC) {
					failed = true;
					sock.close();
					return;
				}
				try {
					RelayPacket pkt = RelayPacket.read(arr);
					if (pkt instanceof RelayPacket.LocalWorlds) {
						worlds = new ArrayList<>(((RelayPacket.LocalWorlds) pkt).worlds);
						failed = false;
						sock.close();
						return;
					} else if (pkt instanceof RelayPacket.Error) {
						failed = true;
						sock.close();
						return;
					} else if (!(pkt instanceof RelayPacket.SpecialUpdate)) {
						throw new IOException("Unexpected packet");
					}
				} catch (IOException e) {
					failed = true;
					sock.close();
					return;
				}
			}
		}
		if (sock.isOpen() && !hasSentHandshake) {
			hasSentHandshake = true;
			try {
				sock.send(new RelayPacket.Handshake(0x04, RelayManager.PREFERRED_PROTOCOL_VERSION, "").write());
			} catch (IOException e) {
				sock.close();
				failed = true;
			}
		}
		if (sock.isClosed() && !hasRecievedAnyData) {
			failed = true;
		}
		if (!sock.isClosed() && EagRuntime.steadyTimeMillis() - openedAt > 10000l) {
			sock.close();
			failed = true;
		}
	}

	public boolean isQueryOpen() {
		return sock != null && !sock.isClosed();
	}

	public boolean isQueryFailed() {
		return failed || sock == null || sock.getState() == EnumEaglerConnectionState.FAILED;
	}

	public void close() {
		if (sock != null) {
			sock.close();
		}
	}

	/** Each entry is {worldName, worldCode}. */
	public List<String[]> getWorlds() {
		return worlds;
	}
}
