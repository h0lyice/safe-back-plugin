package h0lyice.SafeBack;

import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import h0lyice.SafeBack.BackManager.BackEntry;
import h0lyice.SafeBack.BackManager.Reason;

public final class BackCommand implements CommandExecutor {
	private final SafeBackPlugin plugin;
	private final BackManager back;

	public BackCommand(SafeBackPlugin plugin, BackManager back) {
		this.plugin = plugin;
		this.back = back;
	}

	@Override
	public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
		if (!(sender instanceof Player p)) {
			if (sender != null) {
				sender.sendMessage("Players only.");
			}
			return true;
		}

		if (!p.hasPermission("safeback.use")) {
			p.sendMessage("You do not have permission to use /back.");
			return true;
		}

		UUID id = p.getUniqueId();

		int combatSeconds = plugin
			.getConfig()
			.getInt("combat.prevent-back-for-seconds", 10);
		long lastDamage = back.getLastDamageMillis(id);
		long now = System.currentTimeMillis();

		if (combatSeconds > 0 && now - lastDamage < combatSeconds * 1000L) {
			p.sendMessage("You cannot /back while in combat.");
			return true;
		}

		BackEntry entry = back.getBack(id);
		Location target = entry == null ? null : entry.getLocation();

		if (target == null) {
			Location death = p.getLastDeathLocation();
			if (death != null) {
				target = death;
				entry = new BackEntry(death, Reason.DEATH, now);
			}
		}

		if (target == null) {
			p.sendMessage("No previous location stored.");
			return true;
		}

		if (!Safety.isSafeEnough(plugin, target)) {
			p.sendMessage("Back location is not safe enough.");
			return true;
		}

		// Toggle behavior, set /back to return to current location after use
		back.setBack(id, p.getLocation(), Reason.BACK_TOGGLE);

		// Prevent the teleport event from overwriting stored toggle entry
		back.ignoreTeleportStoreForMillis(id, 1500);

		final String reason = entry == null
			? "unknown"
			: entry.getReason().name().toLowerCase();

		p.teleportAsync(target).thenAccept(success -> {
			if (!success) {
				p.sendMessage("Teleport failed.");
				return;
			}

			p.sendMessage("Teleported back (" + reason + ").");
		});

		return true;
	}
}
