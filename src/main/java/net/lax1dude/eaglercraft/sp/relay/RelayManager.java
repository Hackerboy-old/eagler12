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

	private final List<RelayServer> relays = new ArrayList<>();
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
					relays.add(new RelayServer(entry.getString("addr"), entry.getString("comment"),
							entry.getBoolean("primary")));
				}
			} catch (IOException | RuntimeException ignored) {
				relays.clear();
			}
		}
		if (relays.isEmpty()) {
			for (RelayEntry e : EagRuntime.getConfiguration().getRelays()) {
				relays.add(new RelayServer(e));
			}
		}
		normalizePrimary();
	}

	private void ensureLoaded() {
		if (!loaded) {
			load();
		}
	}

	public synchronized List<RelayServer> getRelays() {
		ensureLoaded();
		return new ArrayList<>(relays);
	}

	public synchronized int count() {
		ensureLoaded();
		return relays.size();
	}

	public synchronized RelayServer get(int index) {
		ensureLoaded();
		return relays.get(index);
	}

	public synchronized void add(String address, String comment, boolean primary) {
		ensureLoaded();
		for (RelayServer entry : relays) {
			if (entry.address.equalsIgnoreCase(address)) {
				return;
			}
		}
		relays.add(new RelayServer(address, comment, primary));
		if (primary || relays.size() == 1) {
			setPrimary(relays.size() - 1);
		}
		save();
	}

	public void addNew(String address, String comment, boolean primary) {
		add(address, comment, primary);
		ping();
	}

	public synchronized RelayServer getByURI(String uri) {
		ensureLoaded();
		for (int i = 0; i < relays.size(); ++i) {
			if (relays.get(i).address.equals(uri)) {
				return relays.get(i);
			}
		}
		return null;
	}

	public synchronized int size() {
		return count();
	}

	public synchronized String makeNewRelayName() {
		ensureLoaded();
		String name = "Relay Server #" + (relays.size() + 1);
		boolean again = true;
		int n = relays.size() + 1;
		while (again) {
			again = false;
			for (int i = 0; i < relays.size(); ++i) {
				if (relays.get(i).comment.equals(name)) {
					name = "Relay Server #" + (++n);
					again = true;
					break;
				}
			}
		}
		return name;
	}

	public synchronized void ping() {
		ensureLoaded();
		for (int i = 0; i < relays.size(); ++i) {
			relays.get(i).ping();
		}
	}

	public synchronized void update() {
		ensureLoaded();
		for (int i = 0; i < relays.size(); ++i) {
			relays.get(i).update();
		}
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
			for (RelayServer relay : relays) {
				if (relay.address.equalsIgnoreCase(configured.address)) {
					found = true;
					break;
				}
			}
			if (!found) {
				relays.add(new RelayServer(configured));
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
		RelayServer selected = relays.remove(index);
		relays.add(0, selected);
		for (int i = 0; i < relays.size(); ++i) {
			relays.get(i).setPrimary(i == 0);
		}
		save();
	}

	private void normalizePrimary() {
		boolean found = false;
		for (int i = 0; i < relays.size(); ++i) {
			RelayServer entry = relays.get(i);
			boolean primary = entry.isPrimary() && !found;
			found |= primary;
			entry.setPrimary(primary);
		}
		if (!found && !relays.isEmpty()) {
			relays.get(0).setPrimary(true);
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
			for (RelayServer entry : relays) {
				NBTTagCompound tag = new NBTTagCompound();
				tag.setString("addr", entry.address);
				tag.setString("comment", entry.comment);
				tag.setBoolean("primary", entry.isPrimary());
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

	public RelaySocket connectHandshake(RelayServer relay, int role, String code) {
		int timeout = net.minecraft.client.Minecraft.getMinecraft().gameSettings.relayTimeout * 1000;
		RelaySocket socket = new RelaySocket(relay.address);
		if (!socket.waitUntilOpen(timeout)) {
			socket.close();
			return null;
		}
		socket.writePacket(new RelayPacket.Handshake(role, PREFERRED_PROTOCOL_VERSION, code));
		long start = EagRuntime.steadyTimeMillis();
		while (!socket.isClosed() && !socket.isFailed()
				&& EagRuntime.steadyTimeMillis() - start < timeout) {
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
			if (relays.get(i).isPrimary()) {
				primary = i;
				break;
			}
		}
		for (int offset = 0; offset < relays.size(); ++offset) {
			RelayServer relay = relays.get((primary + offset) % relays.size());
			progress.accept(relay.address);
			RelaySocket socket = connectHandshake(relay, role, code);
			if (socket != null) {
				return socket;
			}
		}
		return null;
	}
}
