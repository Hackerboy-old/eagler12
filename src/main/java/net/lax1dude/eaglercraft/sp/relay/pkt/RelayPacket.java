package net.lax1dude.eaglercraft.sp.relay.pkt;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Relay protocol v1 packets. The relay wire protocol is independent of the
 * Minecraft protocol version.
 */
public abstract class RelayPacket {

	public static final class Handshake extends RelayPacket {
		public int connectionType;
		public int connectionVersion;
		public String connectionCode;

		public Handshake() {
		}

		public Handshake(int type, int version, String code) {
			connectionType = type;
			connectionVersion = version;
			connectionCode = code;
		}

		@Override
		protected void read(DataInputStream in) throws IOException {
			connectionType = readUnsignedByte(in);
			connectionVersion = readUnsignedByte(in);
			connectionCode = readString8(in);
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			out.writeByte(connectionType);
			out.writeByte(connectionVersion);
			writeString8(out, connectionCode);
		}
	}

	public static final class IceServers extends RelayPacket {
		public final List<IceServer> servers = new ArrayList<>();

		@Override
		protected void read(DataInputStream in) throws IOException {
			servers.clear();
			int count = in.readUnsignedShort();
			for (int i = 0; i < count; ++i) {
				int type = readUnsignedByte(in);
				if (type != 'S' && type != 'T') {
					throw new IOException("Unknown ICE server type: " + type);
				}
				servers.add(new IceServer(readString16(in), type == 'T', readString8(in), readString8(in)));
			}
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			out.writeShort(servers.size());
			for (IceServer server : servers) {
				out.writeByte(server.authenticated ? 'T' : 'S');
				writeString16(out, server.address);
				writeString8(out, server.username);
				writeString8(out, server.password);
			}
		}
	}

	public static final class IceServer {
		public final String address;
		public final boolean authenticated;
		public final String username;
		public final String password;

		public IceServer(String address, boolean authenticated, String username, String password) {
			this.address = address;
			this.authenticated = authenticated;
			this.username = username;
			this.password = password;
		}

		public String toIceString() {
			return username == null || username.isEmpty() ? address : address + ";" + username + ";" + password;
		}
	}

	public static final class NewClient extends RelayPacket {
		public String clientId;

		public NewClient() {
		}

		public NewClient(String clientId) {
			this.clientId = clientId;
		}

		@Override
		protected void read(DataInputStream in) throws IOException {
			clientId = readString8(in);
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			writeString8(out, clientId);
		}
	}

	public static final class Signal extends RelayPacket {
		public String peerId;
		public String data;

		public Signal() {
		}

		public Signal(String peerId, String data) {
			this.peerId = peerId;
			this.data = data;
		}

		@Override
		protected void read(DataInputStream in) throws IOException {
			peerId = readString8(in);
			data = new String(readBytes16(in), StandardCharsets.US_ASCII);
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			writeString8(out, peerId);
			writeBytes16(out, data.getBytes(StandardCharsets.US_ASCII));
		}
	}

	public static final class ClientStatus extends RelayPacket {
		public String clientId;

		public ClientStatus() {
		}

		public ClientStatus(String clientId) {
			this.clientId = clientId;
		}

		@Override
		protected void read(DataInputStream in) throws IOException {
			clientId = readString8(in);
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			writeString8(out, clientId);
		}
	}

	public static final class Error extends RelayPacket {
		public int code;
		public String description;

		public Error() {
		}

		@Override
		protected void read(DataInputStream in) throws IOException {
			code = readUnsignedByte(in);
			description = readString16(in);
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			out.writeByte(code);
			writeString16(out, description);
		}
	}

	public static final class Pong extends RelayPacket {
		public int protocolVersion;
		public String comment = "";
		public String brand = "";

		@Override
		protected void read(DataInputStream in) throws IOException {
			protocolVersion = readUnsignedByte(in);
			comment = readString8(in);
			brand = readString8(in);
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			out.writeByte(protocolVersion);
			writeString8(out, comment);
			writeString8(out, brand);
		}
	}

	public static final class LocalWorlds extends RelayPacket {
		public final List<String[]> worlds = new ArrayList<>();

		@Override
		protected void read(DataInputStream in) throws IOException {
			worlds.clear();
			int count = readUnsignedByte(in);
			for (int i = 0; i < count; ++i) {
				String name = readString8(in);
				String code = readString8(in);
				worlds.add(new String[] { name, code });
			}
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			int count = Math.min(worlds.size(), 255);
			out.writeByte(count);
			for (int i = 0; i < count; ++i) {
				writeString8(out, worlds.get(i)[0]);
				writeString8(out, worlds.get(i)[1]);
			}
		}
	}

	/** Certificate updates etc. from the relay; the payload is ignored. */
	public static final class SpecialUpdate extends RelayPacket {
		@Override
		protected void read(DataInputStream in) throws IOException {
			in.readUnsignedByte();
			readBytes16(in);
		}

		@Override
		protected void write(DataOutputStream out) throws IOException {
			throw new IOException("Not supported");
		}
	}

	private static final int HANDSHAKE = 0x00;
	private static final int LOCAL_WORLDS = 0x07;
	private static final int PONG = 0x69;
	private static final int SPECIAL_UPDATE = 0x70;
	private static final int ICE_SERVERS = 0x01;
	private static final int NEW_CLIENT = 0x02;
	private static final int ICE_CANDIDATE = 0x03;
	private static final int DESCRIPTION = 0x04;
	private static final int CLIENT_SUCCESS = 0x05;
	private static final int CLIENT_FAILURE = 0x06;
	private static final int ERROR = 0xFF;

	public static RelayPacket read(byte[] bytes) throws IOException {
		if (bytes == null || bytes.length < 1) {
			throw new IOException("Empty relay packet");
		}
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
		int id = in.readUnsignedByte();
		RelayPacket packet;
		switch (id) {
		case HANDSHAKE:
			packet = new Handshake();
			break;
		case ICE_SERVERS:
			packet = new IceServers();
			break;
		case NEW_CLIENT:
			packet = new NewClient();
			break;
		case ICE_CANDIDATE:
		case DESCRIPTION:
			packet = new Signal();
			break;
		case CLIENT_SUCCESS:
		case CLIENT_FAILURE:
			packet = new ClientStatus();
			break;
		case ERROR:
			packet = new Error();
			break;
		case LOCAL_WORLDS:
			packet = new LocalWorlds();
			break;
		case PONG:
			packet = new Pong();
			break;
		case SPECIAL_UPDATE:
			packet = new SpecialUpdate();
			break;
		default:
			throw new IOException("Unknown relay packet ID: " + id);
		}
		packet.packetId = id;
		packet.read(in);
		if (in.available() != 0) {
			throw new IOException("Trailing bytes in relay packet " + id);
		}
		return packet;
	}

	protected int packetId;

	public int packetId() {
		return packetId;
	}

	public byte[] write() throws IOException {
		int id = packetId;
		if (this instanceof Handshake) {
			id = HANDSHAKE;
		} else if (this instanceof IceServers) {
			id = ICE_SERVERS;
		} else if (this instanceof NewClient) {
			id = NEW_CLIENT;
		} else if (this instanceof Signal) {
			id = packetId == DESCRIPTION ? DESCRIPTION : ICE_CANDIDATE;
		} else if (this instanceof ClientStatus) {
			id = packetId == CLIENT_FAILURE ? CLIENT_FAILURE : CLIENT_SUCCESS;
		} else if (this instanceof Error) {
			id = ERROR;
		} else if (this instanceof LocalWorlds) {
			id = LOCAL_WORLDS;
		} else if (this instanceof Pong) {
			id = PONG;
		} else {
			throw new IOException("Unsupported relay packet class: " + getClass().getName());
		}
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		bytes.write(id);
		write(new DataOutputStream(bytes));
		return bytes.toByteArray();
	}

	public static Signal iceCandidate(String peerId, String data) {
		Signal packet = new Signal(peerId, data);
		packet.packetId = ICE_CANDIDATE;
		return packet;
	}

	public static Signal description(String peerId, String data) {
		Signal packet = new Signal(peerId, data);
		packet.packetId = DESCRIPTION;
		return packet;
	}

	public static ClientStatus clientSuccess(String peerId) {
		ClientStatus packet = new ClientStatus(peerId);
		packet.packetId = CLIENT_SUCCESS;
		return packet;
	}

	public static ClientStatus clientFailure(String peerId) {
		ClientStatus packet = new ClientStatus(peerId);
		packet.packetId = CLIENT_FAILURE;
		return packet;
	}

	private static int readUnsignedByte(DataInputStream in) throws IOException {
		int value = in.read();
		if (value < 0) {
			throw new EOFException();
		}
		return value;
	}

	private static String readString8(DataInputStream in) throws IOException {
		int length = readUnsignedByte(in);
		byte[] bytes = new byte[length];
		in.readFully(bytes);
		return new String(bytes, StandardCharsets.US_ASCII);
	}

	private static String readString16(DataInputStream in) throws IOException {
		int length = in.readUnsignedShort();
		byte[] bytes = new byte[length];
		in.readFully(bytes);
		return new String(bytes, StandardCharsets.US_ASCII);
	}

	private static byte[] readBytes16(DataInputStream in) throws IOException {
		int length = in.readUnsignedShort();
		byte[] bytes = new byte[length];
		in.readFully(bytes);
		return bytes;
	}

	private static void writeString8(DataOutputStream out, String value) throws IOException {
		byte[] bytes = value == null ? new byte[0] : value.getBytes(StandardCharsets.US_ASCII);
		if (bytes.length > 255) {
			throw new IOException("Relay string exceeds 255 bytes");
		}
		out.writeByte(bytes.length);
		out.write(bytes);
	}

	private static void writeString16(DataOutputStream out, String value) throws IOException {
		byte[] bytes = value == null ? new byte[0] : value.getBytes(StandardCharsets.US_ASCII);
		writeBytes16(out, bytes);
	}

	private static void writeBytes16(DataOutputStream out, byte[] bytes) throws IOException {
		if (bytes.length > 65535) {
			throw new IOException("Relay field exceeds 65535 bytes");
		}
		out.writeShort(bytes.length);
		out.write(bytes);
	}

	protected abstract void read(DataInputStream in) throws IOException;

	protected abstract void write(DataOutputStream out) throws IOException;
}
