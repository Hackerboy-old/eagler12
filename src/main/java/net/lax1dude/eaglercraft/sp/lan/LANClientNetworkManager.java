package net.lax1dude.eaglercraft.sp.lan;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.EagUtils;
import net.lax1dude.eaglercraft.EaglerZLIB;
import net.lax1dude.eaglercraft.internal.EnumEaglerConnectionState;
import net.lax1dude.eaglercraft.internal.PlatformWebRTC;
import net.lax1dude.eaglercraft.sp.relay.RelayManager;
import net.lax1dude.eaglercraft.sp.relay.RelayServer;
import net.lax1dude.eaglercraft.sp.relay.RelaySocket;
import net.lax1dude.eaglercraft.sp.relay.pkt.RelayPacket;
import net.minecraft.network.EnumConnectionState;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

public class LANClientNetworkManager extends NetworkManager {

	public static final int FRAGMENT_SIZE = 0xFF00;
	private static final int TIMEOUT_MS = 10000;

	private final String code;
	private final String relay;
	private final List<byte[]> fragments = new ArrayList<>();
	private boolean firstPacket = true;

	private LANClientNetworkManager(String code, String relay) {
		super("");
		this.code = code;
		this.relay = relay;
	}

	@Override
	public void connect() {
		fragments.clear();
		firstPacket = true;
		clientDisconnected = false;
	}

	@Override
	public EnumEaglerConnectionState getConnectStatus() {
		return clientDisconnected || PlatformWebRTC.clientLANClosed()
				? EnumEaglerConnectionState.CLOSED : EnumEaglerConnectionState.CONNECTED;
	}

	public static LANClientNetworkManager connectToWorld(String code) {
		return connectToWorld(code, RelayManager.relayManager.getWorkingRelay((relay) -> {
		}, 0x02, code));
	}

	public static LANClientNetworkManager connectToWorld(String code, RelayServer relay) {
		return connectToWorld(code, RelayManager.relayManager.connectHandshake(relay, 0x02, code));
	}

	private static LANClientNetworkManager connectToWorld(String code, RelaySocket socket) {
		if (socket == null) {
			return null;
		}
		PlatformWebRTC.clearLANClientState();
		long start = EagRuntime.steadyTimeMillis();
		while (!socket.isClosed() && !socket.isFailed()
				&& EagRuntime.steadyTimeMillis() - start < TIMEOUT_MS) {
			socket.update();
			RelayPacket packet = socket.readPacket();
			if (packet instanceof RelayPacket.IceServers) {
				List<String> iceServers = new ArrayList<>();
				for (RelayPacket.IceServer server : ((RelayPacket.IceServers) packet).servers) {
					iceServers.add(server.toIceString());
				}
				PlatformWebRTC.clientLANSetICEServersAndConnect(
						iceServers.toArray(new String[iceServers.size()]));
				String offer = awaitDescription();
				if (offer == null) {
					break;
				}
				socket.writePacket(RelayPacket.description("", offer));
				String peerId = null;
				while (!socket.isClosed() && !socket.isFailed()
						&& EagRuntime.steadyTimeMillis() - start < TIMEOUT_MS * 2L) {
					socket.update();
					packet = socket.readPacket();
					if (packet instanceof RelayPacket.Signal
							&& packet.packetId() == 0x04) {
						RelayPacket.Signal signal = (RelayPacket.Signal) packet;
						peerId = signal.peerId;
						PlatformWebRTC.clientLANSetDescription(signal.data);
						String candidate = awaitCandidate();
						if (candidate == null) {
							break;
						}
						socket.writePacket(RelayPacket.iceCandidate("", candidate));
						continue;
					}
					if (packet instanceof RelayPacket.Signal && packet.packetId() == 0x03) {
						RelayPacket.Signal signal = (RelayPacket.Signal) packet;
						peerId = signal.peerId;
						PlatformWebRTC.clientLANSetICECandidate(signal.data);
						long channelWait = EagRuntime.steadyTimeMillis();
						while (!socket.isClosed() && !socket.isFailed()
								&& EagRuntime.steadyTimeMillis() - channelWait < TIMEOUT_MS) {
							if (PlatformWebRTC.clientLANAwaitChannel()) {
								socket.writePacket(RelayPacket.clientSuccess(peerId));
								socket.close();
								return new LANClientNetworkManager(code, socket.getURI());
							}
							EagUtils.sleep(20);
						}
						if (peerId != null) {
							socket.writePacket(RelayPacket.clientFailure(peerId));
						}
						break;
					}
					if (packet instanceof RelayPacket.Error || packet != null) {
						break;
					}
					EagUtils.sleep(20);
				}
				break;
			}
			if (packet != null) {
				break;
			}
			EagUtils.sleep(20);
		}
		socket.close();
		PlatformWebRTC.clientLANCloseConnection();
		return null;
	}

	private static String awaitDescription() {
		long start = EagRuntime.steadyTimeMillis();
		while (EagRuntime.steadyTimeMillis() - start < TIMEOUT_MS) {
			String description = PlatformWebRTC.clientLANAwaitDescription();
			if (description != null) {
				return description;
			}
			EagUtils.sleep(20);
		}
		return null;
	}

	private static String awaitCandidate() {
		long start = EagRuntime.steadyTimeMillis();
		while (EagRuntime.steadyTimeMillis() - start < TIMEOUT_MS) {
			String candidate = PlatformWebRTC.clientLANAwaitICECandidate();
			if (candidate != null) {
				return candidate;
			}
			EagUtils.sleep(20);
		}
		return null;
	}

	@Override
	public void sendPacket(Packet packet) {
		if (!isChannelOpen()) {
			return;
		}
		int packetId;
		try {
			packetId = packetState.getPacketId(EnumPacketDirection.SERVERBOUND, packet);
		} catch (Throwable t) {
			logger.error("Incorrect packet for state: {}", packet.getClass().getSimpleName());
			return;
		}
		temporaryBuffer.clear();
		temporaryBuffer.writeVarIntToBuffer(packetId);
		try {
			packet.writePacketData(temporaryBuffer);
		} catch (IOException ex) {
			logger.error("Failed to serialize packet {}", packet.getClass().getSimpleName(), ex);
			return;
		}
		int length = temporaryBuffer.readableBytes();
		int payloadSize = FRAGMENT_SIZE - 1;
		do {
			int fragmentLength = Math.min(length, payloadSize);
			byte[] fragment = new byte[fragmentLength + 1];
			temporaryBuffer.readBytes(fragment, 1, fragmentLength);
			fragment[0] = (byte) (temporaryBuffer.readableBytes() == 0 ? 0 : 1);
			PlatformWebRTC.clientLANSendPacket(fragment);
			length = temporaryBuffer.readableBytes();
		} while (length > 0);
	}

	@Override
	public boolean isLocalChannel() {
		return true;
	}

	@Override
	public boolean isChannelOpen() {
		return !clientDisconnected && !PlatformWebRTC.clientLANClosed();
	}

	@Override
	public void processReceivedPackets() throws IOException {
		if (nethandler == null) {
			return;
		}
		int count = PlatformWebRTC.clientLANAvailable();
		for (int i = 0; i < count; ++i) {
			byte[] data = PlatformWebRTC.clientLANReadPacket();
			if (data == null || data.length == 0) {
				continue;
			}
			if (firstPacket) {
				if (data.length == 31 && data[0] == (byte) 0xFF
						&& data[1] == 0 && data[2] == 0x0E) {
					closeChannel(new TextComponentTranslation("singleplayer.outdatedLANServerKick"));
					firstPacket = false;
					return;
				}
				firstPacket = false;
			}

			byte[] fullData;
			int offset = 0;
			boolean compressed;
			if (data[0] == 0 || data[0] == 2) {
				if (fragments.isEmpty()) {
					fullData = data;
					offset = 1;
				} else {
					fragments.add(data);
					fullData = joinFragments();
				}
				compressed = data[0] == 2;
			} else if (data[0] == 1) {
				fragments.add(data);
				continue;
			} else {
				logger.warn("Ignoring LAN frame with invalid fragment type {}", data[0] & 0xFF);
				continue;
			}
			if (compressed) {
				if (fullData.length - offset < 4) {
					throw new IOException("Invalid compressed LAN packet");
				}
				int size = ((fullData[offset] & 0xFF) << 24) | ((fullData[offset + 1] & 0xFF) << 16)
						| ((fullData[offset + 2] & 0xFF) << 8) | (fullData[offset + 3] & 0xFF);
				if (size < 0 || size > 0x1000000) {
					throw new IOException("Invalid decompressed LAN packet size: " + size);
				}
				byte[] uncompressed = new byte[size];
				int actual = EaglerZLIB.inflateFull(fullData, offset + 4,
						fullData.length - offset - 4, uncompressed, 0, size);
				if (actual != size) {
					throw new IOException("Incorrect decompressed LAN packet length");
				}
				fullData = uncompressed;
				offset = 0;
			}
			ByteBuf buffer = Unpooled.buffer(fullData, fullData.length);
			buffer.writerIndex(fullData.length);
			buffer.readerIndex(offset);
			PacketBuffer input = new PacketBuffer(buffer);
			int packetId = input.readVarIntFromBuffer();
			Packet packet;
			try {
				packet = packetState.getPacket(EnumPacketDirection.CLIENTBOUND, packetId);
			} catch (IllegalAccessException | InstantiationException ex) {
				throw new IOException("Invalid LAN packet ID " + packetId, ex);
			}
			if (packet == null) {
				throw new IOException("Undefined LAN packet ID " + packetId + " in " + packetState);
			}
			try {
				packet.readPacketData(input);
			} catch (Throwable t) {
				throw new IOException("Failed to read packet type '" + packet.getClass().getSimpleName() + "'", t);
			}
			try {
				packet.processPacket(nethandler);
			} catch (Throwable t) {
				logger.error("Failed to process {}! It will be skipped.", packet.getClass().getSimpleName());
				logger.error(t);
			}
		}
	}

	private byte[] joinFragments() {
		int size = 0;
		for (byte[] fragment : fragments) {
			size += fragment.length - 1;
		}
		byte[] result = new byte[size];
		int offset = 0;
		for (byte[] fragment : fragments) {
			System.arraycopy(fragment, 1, result, offset, fragment.length - 1);
			offset += fragment.length - 1;
		}
		fragments.clear();
		return result;
	}

	@Override
	public void closeChannel(ITextComponent reason) {
		if (!PlatformWebRTC.clientLANClosed()) {
			PlatformWebRTC.clientLANCloseConnection();
		}
		doClientDisconnect(reason);
	}

	@Override
	public boolean checkDisconnected() {
		if (PlatformWebRTC.clientLANClosed() && !clientDisconnected) {
			try {
				processReceivedPackets();
			} catch (IOException ignored) {
			}
			doClientDisconnect(new TextComponentTranslation("disconnect.endOfStream"));
		}
		return clientDisconnected;
	}
}
