package h0lyice.SafeBack;

import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class BackListener implements Listener {
	private final SafeBackPlugin plugin;
	private final BackManager back;

	public BackListener(SafeBackPlugin plugin, BackManager back) {
		this.plugin = plugin;
		this.back = back;
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onTeleport(PlayerTeleportEvent e) {
		Player p = e.getPlayer();
		UUID id = p.getUniqueId();

		if (back.shouldIgnoreTeleportStore(id)) {
			return;
		}

		// Store the "from" location as the candidate /back target
		back.setBack(id, e.getFrom(), BackManager.Reason.TELEPORT);

		// Also snapshot movement baseline to avoid immediate move snapshot spam
		back.setLastMoveSnapshot(id, e.getTo());
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onDeath(PlayerDeathEvent e) {
		Player p = e.getEntity();
		UUID id = p.getUniqueId();

		Location paperDeath = p.getLastDeathLocation();
		if (paperDeath != null) {
			back.setBack(id, paperDeath, BackManager.Reason.DEATH);
			return;
		}

		back.setBack(id, p.getLocation(), BackManager.Reason.DEATH);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onMove(PlayerMoveEvent e) {
		Player p = e.getPlayer();
		UUID id = p.getUniqueId();

		Location from = e.getFrom();
		Location to = e.getTo();

		if (from.getWorld() != to.getWorld()) {
			return;
		}

		// Large fall logic, record ledge when fall distance crosses threshold
		double fallThreshold = plugin
			.getConfig()
			.getDouble("fall.record-when-fall-distance-at-least", 8.0);

		if (p.getFallDistance() >= fallThreshold && !back.isFallRecorded(id)) {
			back.setBack(id, from, BackManager.Reason.LARGE_FALL);
			back.setFallRecorded(id, true);
		}

		if (p.getFallDistance() <= 0.0f) {
			back.setFallRecorded(id, false);
		}

		// Movement snapshot logic, only store when moved enough
		double snapDist = plugin
			.getConfig()
			.getDouble("movement.snapshot-distance-blocks", 6.0);

		double snapDistSq = snapDist * snapDist;

		Location lastSnap = back.getLastMoveSnapshot(id);
		if (lastSnap == null || lastSnap.getWorld() != to.getWorld()) {
			back.setLastMoveSnapshot(id, to);
			return;
		}

		if (lastSnap.distanceSquared(to) >= snapDistSq) {
			// Store the previous meaningful spot
			back.setBack(id, lastSnap, BackManager.Reason.MOVE_SNAPSHOT);
			back.setLastMoveSnapshot(id, to);
		}
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onDamage(EntityDamageEvent e) {
		if (!(e.getEntity() instanceof Player p)) {
			return;
		}
		back.markDamagedNow(p.getUniqueId());
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		back.clear(e.getPlayer().getUniqueId());
	}
}
