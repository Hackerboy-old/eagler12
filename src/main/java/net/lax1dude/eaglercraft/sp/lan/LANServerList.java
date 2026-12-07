package net.lax1dude.eaglercraft.sp.lan;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.internal.PlatformWebRTC;
import net.lax1dude.eaglercraft.sp.relay.RelayManager;
import net.lax1dude.eaglercraft.sp.relay.RelayServer;
import net.lax1dude.eaglercraft.sp.relay.RelayWorldsQuery;

/** Shared worlds advertised by the configured relays, shown in the Multiplayer list. */
public class LANServerList {

	private final List<LanServer> lanServersList = new LinkedList<>();
	private final Map<String, RelayWorldsQuery> lanServersQueryList = new LinkedHashMap<>();
	private final Set<String> deadURIs = new HashSet<>();

	private long lastRefresh = 0l;
	private int refreshCounter = 0;

	/** @return true if the list of worlds changed */
	public boolean update() {
		long millis = EagRuntime.steadyTimeMillis();
		if (millis - lastRefresh > 20000l) {
			if (++refreshCounter < 10) {
				refresh();
			} else {
				lastRefresh = millis;
			}
			return false;
		}
		boolean changed = false;
		Iterator<Entry<String, RelayWorldsQuery>> itr = lanServersQueryList.entrySet().iterator();
		while (itr.hasNext()) {
			Entry<String, RelayWorldsQuery> etr = itr.next();
			String uri = etr.getKey();
			RelayWorldsQuery q = etr.getValue();
			q.update();
			if (q.isQueryOpen()) {
				continue;
			}
			itr.remove();
			if (q.isQueryFailed()) {
				deadURIs.add(uri);
				Iterator<LanServer> itr2 = lanServersList.iterator();
				while (itr2.hasNext()) {
					if (itr2.next().lanServerRelay.address.equals(uri)) {
						itr2.remove();
						changed = true;
					}
				}
				continue;
			}
			RelayServer rl = RelayManager.relayManager.getByURI(uri);
			for (LanServer l : lanServersList) {
				if (l.lanServerRelay.address.equals(uri)) {
					l.flagged = false;
				}
			}
			if (rl != null) {
				for (String[] world : q.getWorlds()) {
					boolean found = false;
					for (LanServer l2 : lanServersList) {
						if (l2.lanServerRelay.address.equals(uri) && l2.lanServerCode.equals(world[1])) {
							l2.lanServerMotd = world[0];
							l2.flagged = true;
							found = true;
							break;
						}
					}
					if (!found) {
						lanServersList.add(new LanServer(world[0], rl, world[1]));
						changed = true;
					}
				}
			}
			Iterator<LanServer> itr2 = lanServersList.iterator();
			while (itr2.hasNext()) {
				LanServer l = itr2.next();
				if (l.lanServerRelay.address.equals(uri) && !l.flagged) {
					itr2.remove();
					changed = true;
				}
			}
		}
		return changed;
	}

	public void forceRefresh() {
		deadURIs.clear();
		refreshCounter = 0;
		refresh();
	}

	private void refresh() {
		lastRefresh = EagRuntime.steadyTimeMillis();
		if (PlatformWebRTC.supported()) {
			for (int i = 0, l = RelayManager.relayManager.count(); i < l; ++i) {
				RelayServer srv = RelayManager.relayManager.get(i);
				if (!lanServersQueryList.containsKey(srv.address) && !deadURIs.contains(srv.address)) {
					lanServersQueryList.put(srv.address, new RelayWorldsQuery(srv.address));
				}
			}
		}
	}

	public LanServer getServer(int idx) {
		return lanServersList.get(idx);
	}

	public int countServers() {
		return lanServersList.size();
	}

	public class LanServer {

		private String lanServerMotd;
		private final RelayServer lanServerRelay;
		private final String lanServerCode;

		protected boolean flagged = true;

		protected LanServer(String lanServerMotd, RelayServer lanServerRelay, String lanServerCode) {
			this.lanServerMotd = lanServerMotd;
			this.lanServerRelay = lanServerRelay;
			this.lanServerCode = lanServerCode;
		}

		public String getLanServerMotd() {
			return lanServerMotd;
		}

		public RelayServer getLanServerRelay() {
			return lanServerRelay;
		}

		public String getLanServerCode() {
			return lanServerCode;
		}
	}
}
