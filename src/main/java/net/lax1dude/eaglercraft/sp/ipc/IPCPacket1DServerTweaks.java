package net.lax1dude.eaglercraft.sp.ipc;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/**
 * Copyright (c) 2023-2024 lax1dude. All Rights Reserved.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 * 
 */
public class IPCPacket1DServerTweaks implements IPCPacketBase {

	public static final int ID = 0x1D;

	public static final int FLAG_FAST_HOPPER = 1;
	public static final int FLAG_CLUMP_XP = 2;
	public static final int FLAG_FAST_CRAFTING = 4;

	public int flags;
	public int idleAiRange;

	public IPCPacket1DServerTweaks() {
	}

	public IPCPacket1DServerTweaks(int flags, int idleAiRange) {
		this.flags = flags;
		this.idleAiRange = idleAiRange;
	}

	@Override
	public void deserialize(DataInput bin) throws IOException {
		flags = bin.readUnsignedByte();
		idleAiRange = bin.readUnsignedShort();
	}

	@Override
	public void serialize(DataOutput bin) throws IOException {
		bin.writeByte(flags);
		bin.writeShort(idleAiRange);
	}

	@Override
	public int id() {
		return ID;
	}

	@Override
	public int size() {
		return 3;
	}

}
