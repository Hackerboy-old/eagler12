package net.lax1dude.eaglercraft.sp.relay;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.EaglerInputStream;
import net.lax1dude.eaglercraft.EaglerOutputStream;
import net.lax1dude.eaglercraft.sp.relay.pkt.RelayPacket;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public class RelayManager {

	public static final RelayManager relayManager = new RelayManager();
	public static final int PREFERRED_PROTOCOL_VERSION = 1;
	private static final int CONNECT_TIMEOUT_MS = 10000;

	private final List<RelayEntry> relays = new ArrayList<>();
	private boolean loaded;

	public synchronized void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		byte[] stored = EagRuntime.getStorage("r");
		if (stored != null) {
			try {
				NBTTagCompound root = CompressedStreamTools.readCompressed(new EaglerInputStream(stored));
				NBTTagList list = root.getTagList("relays", 10);
				for (int i = 0; i < list.tagCount(); ++i) {
					NBTTagCompound entry = list.getCompoundTagAt(i);
					relays.add(new RelayEntry(entry.getString("addr"), entry.getString("comment"),
							entry.getBoolean("primary")));
				}
			} catch (IOException | RuntimeException ignored) {
				relays.clear();
			}
		}
		if (relays.isEmpty()) {
			relays.addAll(EagRuntime.getConfiguration().getRelays());
		}
		normalizePrimary();
	}

	private void ensureLoaded() {
		if (!loaded) {
			load();
		}
	}

	public synchronized List<RelayEntry> getRelays() {
		ensureLoaded();
		return new ArrayList<>(relays);
	}

	public synchronized int count() {
		ensureLoaded();
		return relays.size();
	}

	public synchronized RelayEntry get(int index) {
		ensureLoaded();
		return relays.get(index);
	}

	public synchronized void add(String address, String comment, boolean primary) {
		ensureLoaded();
		for (RelayEntry entry : relays) {
			if (entry.address.equalsIgnoreCase(address)) {
				return;
			}
		}
		relays.add(new RelayEntry(address, comment, primary));
		if (primary || relays.size() == 1) {
			setPrimary(relays.size() - 1);
		}
		save();
	}

	public synchronized void remove(int index) {
		ensureLoaded();
		if (index >= 0 && index < relays.size()) {
			relays.remove(index);
			normalizePrimary();
			save();
		}
	}

	public synchronized void loadDefaults() {
		ensureLoaded();
		for (RelayEntry configured : EagRuntime.getConfiguration().getRelays()) {
			boolean found = false;
			for (RelayEntry relay : relays) {
				if (relay.address.equalsIgnoreCase(configured.address)) {
					found = true;
					break;
				}
			}
			if (!found) {
				relays.add(configured);
			}
		}
		normalizePrimary();
		save();
	}

	public synchronized void setPrimary(int index) {
		ensureLoaded();
		if (index < 0 || index >= relays.size()) {
			return;
		}
		RelayEntry selected = relays.remove(index);
		relays.add(0, new RelayEntry(selected.address, selected.comment, true));
		for (int i = 1; i < relays.size(); ++i) {
			RelayEntry entry = relays.get(i);
			relays.set(i, new RelayEntry(entry.address, entry.comment, false));
		}
		save();
	}

	private void normalizePrimary() {
		boolean found = false;
		for (int i = 0; i < relays.size(); ++i) {
			RelayEntry entry = relays.get(i);
			boolean primary = entry.primary && !found;
			found |= primary;
			relays.set(i, new RelayEntry(entry.address, entry.comment, primary));
		}
		if (!found && !relays.isEmpty()) {
			RelayEntry first = relays.get(0);
			relays.set(0, new RelayEntry(first.address, first.comment, true));
		}
	}

	public synchronized void save() {
		ensureLoaded();
		if (relays.isEmpty()) {
			EagRuntime.setStorage("r", null);
			return;
		}
		try {
			NBTTagList list = new NBTTagList();
			for (RelayEntry entry : relays) {
				NBTTagCompound tag = new NBTTagCompound();
				tag.setString("addr", entry.address);
				tag.setString("comment", entry.comment);
				tag.setBoolean("primary", entry.primary);
				list.appendTag(tag);
			}
			NBTTagCompound root = new NBTTagCompound();
			root.setTag("relays", list);
			EaglerOutputStream out = new EaglerOutputStream();
			CompressedStreamTools.writeCompressed(root, out);
			EagRuntime.setStorage("r", out.toByteArray());
		} catch (IOException ex) {
			throw new IllegalStateException("Could not save relay list", ex);
		}
	}

	public RelaySocket connectHandshake(RelayEntry relay, int role, String code) {
		RelaySocket socket = new RelaySocket(relay.address);
		if (!socket.waitUntilOpen(CONNECT_TIMEOUT_MS)) {
			socket.close();
			return null;
		}
		socket.writePacket(new RelayPacket.Handshake(role, PREFERRED_PROTOCOL_VERSION, code));
		long start = EagRuntime.steadyTimeMillis();
		while (!socket.isClosed() && !socket.isFailed()
				&& EagRuntime.steadyTimeMillis() - start < CONNECT_TIMEOUT_MS) {
			socket.update();
			RelayPacket packet = socket.readPacket();
			if (packet instanceof RelayPacket.Handshake) {
				RelayPacket.Handshake response = (RelayPacket.Handshake) packet;
				if (response.connectionVersion != PREFERRED_PROTOCOL_VERSION) {
					socket.close();
					return null;
				}
				socket.setHandshakeCode(response.connectionCode);
				return socket;
			}
			if (packet instanceof RelayPacket.Error || packet != null) {
				socket.close();
				return null;
			}
			net.lax1dude.eaglercraft.EagUtils.sleep(20);
		}
		socket.close();
		return null;
	}

	public RelaySocket getWorkingRelay(Consumer<String> progress, int role, String code) {
		ensureLoaded();
		if (relays.isEmpty()) {
			return null;
		}
		int primary = 0;
		for (int i = 0; i < relays.size(); ++i) {
			if (relays.get(i).primary) {
				primary = i;
				break;
			}
		}
		for (int offset = 0; offset < relays.size(); ++offset) {
			RelayEntry relay = relays.get((primary + offset) % relays.size());
			progress.accept(relay.address);
			RelaySocket socket = connectHandshake(relay, role, code);
			if (socket != null) {
				return socket;
			}
		}
		return null;
	}
}
