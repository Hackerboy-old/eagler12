package net.lax1dude.eaglercraft.sp.relay;

import java.io.IOException;
import java.util.List;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.internal.EnumEaglerConnectionState;
import net.lax1dude.eaglercraft.internal.IWebSocketClient;
import net.lax1dude.eaglercraft.internal.IWebSocketFrame;
import net.lax1dude.eaglercraft.internal.PlatformNetworking;
import net.lax1dude.eaglercraft.sp.relay.pkt.RelayPacket;

/** Pings a relay (handshake type 0x03) to get its comment, brand, version and latency. */
public class RelayQueryImpl implements RelayQuery {

	private final IWebSocketClient sock;
	private final String uri;

	private boolean failed;
	private boolean hasSentHandshake = false;
	private boolean hasRecievedAnyData = false;

	private int vers = -1;
	private String comment = "<no comment>";
	private String brand = "<no brand>";

	private long connectionOpenedAt;
	private long connectionPingStart = -1;
	private long connectionPingTimer = -1;

	private VersionMismatch versError = VersionMismatch.UNKNOWN;

	public RelayQueryImpl(String uri) {
		this.uri = uri;
		IWebSocketClient s;
		try {
			connectionOpenedAt = EagRuntime.steadyTimeMillis();
			s = PlatformNetworking.openWebSocketUnsafe(uri);
			s.setEnableStringFrames(false);
		} catch (Throwable t) {
			connectionOpenedAt = 0l;
			sock = null;
			failed = true;
			return;
		}
		sock = s;
	}

	@Override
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
					// rate limited by the relay
					failed = true;
					sock.close();
					return;
				}
				try {
					RelayPacket pkt = RelayPacket.read(arr);
					if (pkt instanceof RelayPacket.Pong) {
						RelayPacket.Pong pong = (RelayPacket.Pong) pkt;
						versError = VersionMismatch.COMPATIBLE;
						if (connectionPingTimer == -1) {
							connectionPingTimer = frames.get(i).getTimestamp() - connectionPingStart;
						}
						vers = pong.protocolVersion;
						comment = pong.comment;
						brand = pong.brand;
						failed = false;
						sock.close();
						return;
					} else if (pkt instanceof RelayPacket.Error) {
						RelayPacket.Error err = (RelayPacket.Error) pkt;
						String s1 = err.description == null ? "" : err.description.toLowerCase();
						if (s1.contains("outdated client") || s1.contains("client outdated")) {
							versError = VersionMismatch.CLIENT_OUTDATED;
						} else if (s1.contains("outdated server") || s1.contains("server outdated")
								|| s1.contains("outdated relay") || s1.contains("server relay")) {
							versError = VersionMismatch.RELAY_OUTDATED;
						} else {
							versError = VersionMismatch.UNKNOWN;
						}
						failed = true;
						sock.close();
						return;
					} else if (!(pkt instanceof RelayPacket.SpecialUpdate)) {
						throw new IOException("Unexpected packet '" + pkt.getClass().getSimpleName() + "'");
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
				connectionPingStart = EagRuntime.steadyTimeMillis();
				sock.send(new RelayPacket.Handshake(0x03, RelayManager.PREFERRED_PROTOCOL_VERSION, "").write());
			} catch (IOException e) {
				sock.close();
				failed = true;
			}
		}
		if (sock.isClosed() && !hasRecievedAnyData) {
			failed = true;
		}
		if (EagRuntime.steadyTimeMillis() - connectionOpenedAt > 10000l) {
			sock.close();
			failed = true;
		}
	}

	@Override
	public boolean isQueryOpen() {
		return sock != null && !sock.isClosed();
	}

	@Override
	public boolean isQueryFailed() {
		return failed || sock == null || sock.getState() == EnumEaglerConnectionState.FAILED;
	}

	@Override
	public RateLimit isQueryRateLimit() {
		return RateLimit.NONE;
	}

	@Override
	public void close() {
		if (sock != null) {
			sock.close();
		}
	}

	@Override
	public int getVersion() {
		return vers;
	}

	@Override
	public String getComment() {
		return comment;
	}

	@Override
	public String getBrand() {
		return brand;
	}

	@Override
	public long getPing() {
		return connectionPingTimer < 1 ? 1 : connectionPingTimer;
	}

	@Override
	public VersionMismatch getCompatible() {
		return versError;
	}
}
