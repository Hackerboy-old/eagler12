package net.lax1dude.eaglercraft.sp.lan;

public abstract class LANPeerEvent {

	public static final class ICECandidate extends LANPeerEvent {
		public final String candidates;

		public ICECandidate(String candidates) {
			this.candidates = candidates;
		}
	}

	public static final class Description extends LANPeerEvent {
		public final String description;

		public Description(String description) {
			this.description = description;
		}
	}

	public static final class DataChannelOpen extends LANPeerEvent {
	}

	public static final class Packet extends LANPeerEvent {
		public final byte[] data;

		public Packet(byte[] data) {
			this.data = data;
		}
	}

	public static final class Disconnected extends LANPeerEvent {
	}
}
