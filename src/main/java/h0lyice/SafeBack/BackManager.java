package h0lyice.SafeBack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;

public final class BackManager {
	public enum Reason {
		MOVE_SNAPSHOT,
		TELEPORT,
		DEATH,
		LARGE_FALL,
		BACK_TOGGLE
	}

	public static final class BackEntry {
		private final Location location;
		private final Reason reason;
		private final long createdAtMillis;

		public BackEntry(Location location, Reason reason, long createdAtMillis) {
			this.location = location;
			this.reason = reason;
			this.createdAtMillis = createdAtMillis;
		}

		public Location getLocation() {
			return location;
		}

		public Reason getReason() {
			return reason;
		}

		public long getCreatedAtMillis() {
			return createdAtMillis;
		}
	}

	private final SafeBackPlugin plugin;

	private final Map<UUID, BackEntry> back = new ConcurrentHashMap<>();
	private final Map<UUID, Location> lastMoveSnapshot = new ConcurrentHashMap<>();
	private final Map<UUID, Long> lastDamageMillis = new ConcurrentHashMap<>();
	private final Map<UUID, Long> ignoreTeleportStoreUntilMillis = new ConcurrentHashMap<>();
	private final Map<UUID, Boolean> fallRecorded = new ConcurrentHashMap<>();

	public BackManager(SafeBackPlugin plugin) {
		this.plugin = plugin;
	}

	public void setBack(UUID uuid, Location loc, Reason reason) {
		if (loc == null || loc.getWorld() == null) {
			return;
		}
		back.put(uuid, new BackEntry(loc.clone(), reason, System.currentTimeMillis()));
	}

	public BackEntry getBack(UUID uuid) {
		return back.get(uuid);
	}

	public void clear(UUID uuid) {
		back.remove(uuid);
		lastMoveSnapshot.remove(uuid);
		lastDamageMillis.remove(uuid);
		ignoreTeleportStoreUntilMillis.remove(uuid);
		fallRecorded.remove(uuid);
	}

	public Location getLastMoveSnapshot(UUID uuid) {
		return lastMoveSnapshot.get(uuid);
	}

	public void setLastMoveSnapshot(UUID uuid, Location loc) {
		if (loc == null || loc.getWorld() == null) {
			return;
		}
		lastMoveSnapshot.put(uuid, loc.clone());
	}

	public void markDamagedNow(UUID uuid) {
		lastDamageMillis.put(uuid, System.currentTimeMillis());
	}

	public long getLastDamageMillis(UUID uuid) {
		return lastDamageMillis.getOrDefault(uuid, 0L);
	}

	public void ignoreTeleportStoreForMillis(UUID uuid, long millis) {
		ignoreTeleportStoreUntilMillis.put(
			uuid,
			System.currentTimeMillis() + millis);
	}

	public boolean shouldIgnoreTeleportStore(UUID uuid) {
		long until = ignoreTeleportStoreUntilMillis.getOrDefault(uuid, 0L);
		return System.currentTimeMillis() <= until;
	}

	public boolean isFallRecorded(UUID uuid) {
		return fallRecorded.getOrDefault(uuid, false);
	}

	public void setFallRecorded(UUID uuid, boolean recorded) {
		fallRecorded.put(uuid, recorded);
	}

	public SafeBackPlugin getPlugin() {
		return plugin;
	}
}
