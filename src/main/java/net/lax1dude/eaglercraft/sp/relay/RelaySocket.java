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

public class RelaySocket {

	private final String uri;
	private final IWebSocketClient socket;
	private final List<RelayPacket> packets = new ArrayList<>();
	private Throwable exception;
	private boolean failed;
	private String handshakeCode;

	public RelaySocket(String uri) {
		this.uri = uri;
		IWebSocketClient client;
		try {
			client = PlatformNetworking.openWebSocketUnsafe(uri);
			client.setEnableStringFrames(false);
		} catch (Throwable t) {
			client = null;
			exception = t;
			failed = true;
		}
		socket = client;
	}

	public String getURI() {
		return uri;
	}

	public String getHandshakeCode() {
		return handshakeCode;
	}

	void setHandshakeCode(String handshakeCode) {
		this.handshakeCode = handshakeCode;
	}

	public boolean isOpen() {
		return socket != null && socket.isOpen();
	}

	public boolean isClosed() {
		return socket == null || socket.isClosed();
	}

	public boolean isFailed() {
		return failed || socket == null || socket.getState() == EnumEaglerConnectionState.FAILED;
	}

	public Throwable getException() {
		Throwable t = exception;
		exception = null;
		return t;
	}

	public void close() {
		if (socket != null) {
			socket.close();
		}
	}

	public void update() {
		if (socket == null) {
			return;
		}
		List<IWebSocketFrame> frames = socket.getNextBinaryFrames();
		if (frames != null) {
			for (IWebSocketFrame frame : frames) {
				try {
					packets.add(RelayPacket.read(frame.getByteArray()));
				} catch (IOException ex) {
					failed = true;
					exception = ex;
					socket.close();
					return;
				}
			}
		}
	}

	public void writePacket(RelayPacket packet) {
		if (socket != null && socket.isOpen()) {
			try {
				socket.send(packet.write());
			} catch (Throwable t) {
				failed = true;
				exception = t;
				socket.close();
			}
		}
	}

	public RelayPacket readPacket() {
		if (packets.isEmpty()) {
			return null;
		}
		return packets.remove(0);
	}

	public RelayPacket nextPacket() {
		return packets.isEmpty() ? null : packets.get(0);
	}

	public boolean waitUntilOpen(long timeout) {
		long start = EagRuntime.steadyTimeMillis();
		while (!isOpen() && !isClosed() && !isFailed()
				&& EagRuntime.steadyTimeMillis() - start < timeout) {
			update();
			net.lax1dude.eaglercraft.EagUtils.sleep(20);
		}
		return isOpen();
	}
}
