package net.lax1dude.eaglercraft.socket.protocol.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import io.netty.buffer.Unpooled;
import net.lax1dude.eaglercraft.sp.server.socket.protocol.ServerV3MessageHandler;
import net.lax1dude.eaglercraft.sp.server.socket.protocol.ServerV4MessageHandler;
import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.socket.protocol.GamePacketOutputBuffer;
import net.lax1dude.eaglercraft.socket.protocol.GamePluginMessageConstants;
import net.lax1dude.eaglercraft.socket.protocol.GamePluginMessageProtocol;
import net.lax1dude.eaglercraft.socket.protocol.pkt.GameMessageHandler;
import net.lax1dude.eaglercraft.socket.protocol.pkt.GameMessagePacket;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.PacketBuffer;

/**
 * Copyright (c) 2024 lax1dude. All Rights Reserved.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 * 
 */
public class GameProtocolMessageController {

	/** Sends raw websocket binary frames, used by the injected (V5) channel */
	public interface IBinarySendFunction {
		void sendBinaryFrame(byte[] contents);
	}


	private static final Logger logger = LogManager.getLogger("GameProtocolMessageController");

	public final GamePluginMessageProtocol protocol;
	public final int sendDirection;
	public final int receiveDirection;
	private final PacketBufferInputWrapper inputStream = new PacketBufferInputWrapper(null);
	private final PacketBufferOutputWrapper outputStream = new PacketBufferOutputWrapper(null);
	private final GameMessageHandler handler;
	private final IPluginMessageSendFunction sendFunction;
	private final List<PacketBuffer> sendQueueV4;
	private final boolean noDelay;

	// V5: packets are injected into the connection as raw binary frames starting with 0xEE
	private final IBinarySendFunction binarySend;
	private final net.lax1dude.eaglercraft.socket.protocol.util.ReusableByteArrayInputStream byteInputStreamSingleton = new net.lax1dude.eaglercraft.socket.protocol.util.ReusableByteArrayInputStream();
	private final net.lax1dude.eaglercraft.socket.protocol.util.ReusableByteArrayOutputStream byteOutputStreamSingleton = new net.lax1dude.eaglercraft.socket.protocol.util.ReusableByteArrayOutputStream();
	private final net.lax1dude.eaglercraft.socket.protocol.util.SimpleInputBufferImpl injectedInput = new net.lax1dude.eaglercraft.socket.protocol.util.SimpleInputBufferImpl(byteInputStreamSingleton);
	private final net.lax1dude.eaglercraft.socket.protocol.util.SimpleOutputBufferImpl injectedOutput = new net.lax1dude.eaglercraft.socket.protocol.util.SimpleOutputBufferImpl(byteOutputStreamSingleton);
	private List<GameMessagePacket> sendQueueV5;
	private int maxMultiPacket = 64;

	public GameProtocolMessageController(GamePluginMessageProtocol protocol, int sendDirection, GameMessageHandler handler,
			IPluginMessageSendFunction sendCallback) {
		this.protocol = protocol;
		this.sendDirection = sendDirection;
		this.receiveDirection = GamePluginMessageConstants.oppositeDirection(sendDirection);
		this.handler = handler;
		this.sendFunction = sendCallback;
		this.binarySend = null;
		this.noDelay = protocol.ver < 4 || EagRuntime.getConfiguration().isEaglerNoDelay();
		this.sendQueueV4 = !noDelay ? new LinkedList<>() : null;
	}

	/** Creates a V5 controller that sends and receives packets as injected binary frames */
	public GameProtocolMessageController(GamePluginMessageProtocol protocol, int sendDirection, GameMessageHandler handler,
			IBinarySendFunction binarySend) {
		this.protocol = protocol;
		this.sendDirection = sendDirection;
		this.receiveDirection = GamePluginMessageConstants.oppositeDirection(sendDirection);
		this.handler = handler;
		this.sendFunction = null;
		this.binarySend = binarySend;
		this.noDelay = EagRuntime.getConfiguration().isEaglerNoDelay();
		this.sendQueueV4 = null;
		this.sendQueueV5 = !noDelay ? new ArrayList<>() : null;
	}

	public boolean isInjected() {
		return binarySend != null;
	}

	public void setMaxMultiPacket(int max) {
		this.maxMultiPacket = max;
	}

	private void handleDecoded(GameMessagePacket pkt) {
		try {
			pkt.handlePacket(handler);
		}catch(Throwable t) {
			logger.error("Failed to handle packet {} in direction {} using handler {}!", pkt.getClass().getSimpleName(),
					GamePluginMessageConstants.getDirectionString(receiveDirection), handler);
			logger.error(t);
		}
	}

	/**
	 * Handles a raw binary frame, returns true if the frame was an injected packet (0xEE) and was consumed
	 */
	public boolean handleInjectedFrame(byte[] data, int offset) throws IOException {
		if(binarySend == null || data.length - offset <= 1 || data[offset] != (byte) 0xEE) {
			return false;
		}
		GameMessagePacket pkt;
		byteInputStreamSingleton.feedBuffer(data, offset);
		injectedInput.readByte();
		if(data[offset + 1] == (byte) 0xFF) {
			if(injectedInput.available() > 32768) {
				throw new IOException("Impossible large multi-packet received: " + injectedInput.available());
			}
			injectedInput.readByte();
			int count = injectedInput.readVarInt();
			for(int i = 0, j, k; i < count; ++i) {
				j = injectedInput.readVarInt();
				injectedInput.setToByteArrayReturns(j - 1);
				k = byteInputStreamSingleton.getReaderIndex() + j;
				if(j < 0 || j > injectedInput.available()) {
					throw new IOException("Packet fragment is too long: " + j + " > " + injectedInput.available());
				}
				pkt = protocol.readPacketV5(receiveDirection, injectedInput);
				if(byteInputStreamSingleton.getReaderIndex() != k) {
					throw new IOException("Packet fragment was the wrong length: " + (j + byteInputStreamSingleton.getReaderIndex() - k) + " != " + j);
				}
				handleDecoded(pkt);
			}
			if(injectedInput.available() > 0) {
				throw new IOException("Leftover data after reading multi-packet! (" + injectedInput.available() + " bytes)");
			}
			return true;
		}
		injectedInput.setToByteArrayReturns(data.length - offset - 2);
		pkt = protocol.readPacketV5(receiveDirection, injectedInput);
		if(byteInputStreamSingleton.available() != 0) {
			throw new IOException("Packet was the wrong length: " + pkt.getClass().getSimpleName());
		}
		handleDecoded(pkt);
		return true;
	}

	private byte[] serializeV5(GameMessagePacket packet) throws IOException {
		int len = packet.length() + 2;
		byteOutputStreamSingleton.feedBuffer(len == 1 ? new byte[64] : new byte[len]);
		byteOutputStreamSingleton.write(0xEE);
		protocol.writePacketV5(sendDirection, injectedOutput, packet);
		byte[] data = byteOutputStreamSingleton.returnBuffer();
		byteOutputStreamSingleton.feedBuffer(null);
		if(len != 1 && data.length != len) {
			logger.warn("Packet {} was the wrong length after serialization, {} != {}", packet.getClass().getSimpleName(),
					data.length, len);
		}
		return data;
	}

	private void flushV5() throws IOException {
		int total = sendQueueV5.size();
		byte[][] buffer = new byte[total][];
		for(int i = 0; i < total; ++i) {
			buffer[i] = serializeV5(sendQueueV5.get(i));
		}
		byte[] dat;
		int start = 0;
		int i, j, sendCount, totalLen, lastLen;
		while(total > start) {
			sendCount = 0;
			totalLen = 0;
			do {
				i = buffer[start + sendCount].length - 1;
				lastLen = GamePacketOutputBuffer.getVarIntSize(i) + i;
				totalLen += lastLen;
				++sendCount;
			}while(totalLen < 32760 && sendCount < total - start && sendCount < maxMultiPacket);
			if(totalLen >= 32760) {
				--sendCount;
				totalLen -= lastLen;
			}
			if(sendCount <= 1) {
				binarySend.sendBinaryFrame(buffer[start++]);
				continue;
			}
			byteOutputStreamSingleton.feedBuffer(new byte[2 + totalLen + GamePacketOutputBuffer.getVarIntSize(sendCount)]);
			injectedOutput.writeShort(0xEEFF);
			injectedOutput.writeVarInt(sendCount);
			for(j = 0; j < sendCount; ++j) {
				dat = buffer[start++];
				i = dat.length - 1;
				injectedOutput.writeVarInt(i);
				injectedOutput.write(dat, 1, i);
			}
			binarySend.sendBinaryFrame(byteOutputStreamSingleton.returnBuffer());
			byteOutputStreamSingleton.feedBuffer(null);
		}
	}

	public boolean handlePacket(String channel, PacketBuffer data) throws IOException {
		GameMessagePacket pkt;
		if(protocol.ver >= 4 && data.readableBytes() > 0 && data.getByte(data.readerIndex()) == (byte) 0xFF
				&& channel.equals(GamePluginMessageConstants.V4_CHANNEL)) {
			data.readByte();
			inputStream.buffer = data;
			int count = inputStream.readVarInt();
			for(int i = 0, j, k; i < count; ++i) {
				j = data.readVarIntFromBuffer();
				k = data.readerIndex() + j;
				if(j > data.readableBytes()) {
					throw new IOException("Packet fragment is too long: " + j + " > " + data.readableBytes());
				}
				pkt = protocol.readPacket(channel, receiveDirection, inputStream);
				if(pkt != null) {
					try {
						pkt.handlePacket(handler);
					}catch(Throwable t) {
						logger.error("Failed to handle packet {} in direction {} using handler {}!", pkt.getClass().getSimpleName(),
								GamePluginMessageConstants.getDirectionString(receiveDirection), handler);
						logger.error(t);
					}
				}else {
					logger.warn("Could not read packet fragment {} of {}, unknown packet", count, i);
				}
				if(data.readerIndex() != k) {
					logger.warn("Packet fragment {} was the wrong length: {} != {}",
							(pkt != null ? pkt.getClass().getSimpleName() : "unknown"), j + data.readerIndex() - k, j);
					data.readerIndex(k);
				}
			}
			if(data.readableBytes() > 0) {
				logger.warn("Leftover data after reading multi-packet! ({} bytes)", data.readableBytes());
			}
			inputStream.buffer = null;
			return true;
		}
		inputStream.buffer = data;
		pkt = protocol.readPacket(channel, receiveDirection, inputStream);
		if(pkt != null && inputStream.available() > 0) {
			logger.warn("Leftover data after reading packet {}! ({} bytes)", pkt.getClass().getSimpleName(), inputStream.available());
		}
		inputStream.buffer = null;
		if(pkt != null) {
			try {
				pkt.handlePacket(handler);
			}catch(Throwable t) {
				logger.error("Failed to handle packet {} in direction {} using handler {}!", pkt.getClass().getSimpleName(),
						GamePluginMessageConstants.getDirectionString(receiveDirection), handler);
				logger.error(t);
			}
			return true;
		}else {
			return false;
		}
	}

	public void sendPacket(GameMessagePacket packet) throws IOException {
		if(binarySend != null) {
			if(sendQueueV5 != null) {
				sendQueueV5.add(packet);
			}else {
				binarySend.sendBinaryFrame(serializeV5(packet));
			}
			return;
		}
		int len = packet.length() + 1;
		PacketBuffer buf = new PacketBuffer(len != 0 ? Unpooled.buffer(len) : Unpooled.buffer(64));
		outputStream.buffer = buf;
		String chan = protocol.writePacket(sendDirection, outputStream, packet);
		outputStream.buffer = null;
		if(chan == null) {
			throw new IOException("Packet " + packet.getClass().getSimpleName() + " has no plugin message channel (V5 packets need the injected channel)");
		}
		int j = buf.writerIndex();
		if(len != 0 && j != len && j + 1 != len) {
			logger.warn("Packet {} was expected to be {} bytes but was serialized to {} bytes!",
					packet.getClass().getSimpleName(), len, j);
		}
		if(sendQueueV4 != null && chan.equals(GamePluginMessageConstants.V4_CHANNEL)) {
			sendQueueV4.add(buf);
		}else {
			sendFunction.sendPluginMessage(chan, buf);
		}
	}

	public void flush() {
		if(sendQueueV5 != null) {
			if(!sendQueueV5.isEmpty()) {
				try {
					flushV5();
				}catch(IOException ex) {
					throw new RuntimeException("Failed to serialize packet multi-packet!", ex);
				}finally {
					sendQueueV5.clear();
				}
			}
			return;
		}
		if(sendQueueV4 != null) {
			int queueLen = sendQueueV4.size();
			PacketBuffer pkt;
			if(queueLen == 0) {
				return;
			}else if(queueLen == 1) {
				pkt = sendQueueV4.remove(0);
				sendFunction.sendPluginMessage(GamePluginMessageConstants.V4_CHANNEL, pkt);
			}else {
				int i, j, sendCount, totalLen, lastLen;
				PacketBuffer sendBuffer;
				while(sendQueueV4.size() > 0) {
					sendCount = 0;
					totalLen = 0;
					Iterator<PacketBuffer> itr = sendQueueV4.iterator();
					do {
						i = itr.next().readableBytes();
						lastLen = GamePacketOutputBuffer.getVarIntSize(i) + i;
						totalLen += lastLen;
						++sendCount;
					}while(totalLen < 32760 && itr.hasNext());
					if(totalLen >= 32760) {
						--sendCount;
						totalLen -= lastLen;
					}
					if(sendCount <= 1) {
						pkt = sendQueueV4.remove(0);
						sendFunction.sendPluginMessage(GamePluginMessageConstants.V4_CHANNEL, pkt);
						continue;
					}
					sendBuffer = new PacketBuffer(Unpooled.buffer(1 + totalLen + GamePacketOutputBuffer.getVarIntSize(sendCount))); 
					sendBuffer.writeByte(0xFF);
					sendBuffer.writeVarIntToBuffer(sendCount);
					for(j = 0; j < sendCount; ++j) {
						pkt = sendQueueV4.remove(0);
						sendBuffer.writeVarIntToBuffer(pkt.readableBytes());
						sendBuffer.writeBytes(pkt);
					}
					sendFunction.sendPluginMessage(GamePluginMessageConstants.V4_CHANNEL, sendBuffer);
				}
			}
		}
	}

	public static GameMessageHandler createClientHandler(int protocolVersion, NetHandlerPlayClient netHandler) {
		switch(protocolVersion) {
		case 2:
		case 3:
			return new ClientV3MessageHandler(netHandler);
		case 4:
			return new ClientV4MessageHandler(netHandler);
		case 5:
			return new ClientV5MessageHandler(netHandler);
		default:
			throw new IllegalArgumentException("Unknown protocol verison: " + protocolVersion);
		}
	}

	public static GameMessageHandler createServerHandler(int protocolVersion, NetHandlerPlayServer netHandler) {
		switch(protocolVersion) {
		case 2:
		case 3:
			return new ServerV3MessageHandler(netHandler);
		case 4:
			return new ServerV4MessageHandler(netHandler);
		default:
			throw new IllegalArgumentException("Unknown protocol verison: " + protocolVersion);
		}
	}
}
