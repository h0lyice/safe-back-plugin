package h0lyice.SafeBack;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public final class Safety {
	private static final Set<Material> DEFAULT_ALWAYS_REJECT = EnumSet.of(
		Material.LAVA,
		Material.FIRE,
		Material.SOUL_FIRE,
		Material.CAMPFIRE,
		Material.SOUL_CAMPFIRE,
		Material.MAGMA_BLOCK,
		Material.CACTUS,
		Material.SWEET_BERRY_BUSH,
		Material.POWDER_SNOW
	);

	private Safety() {}

	public static boolean isSafeEnough(SafeBackPlugin plugin, Location target) {
		if (target == null || target.getWorld() == null) {
			return false;
		}

		World world = target.getWorld();
		if (!world.getWorldBorder().isInside(target)) {
			return false;
		}

		int minY = world.getMinHeight();
		int maxY = world.getMaxHeight();
		if (target.getY() < minY || target.getY() >= maxY) {
			return false;
		}

		boolean rejectNearMinHeight = plugin
			.getConfig()
			.getBoolean("safety.reject-if-near-min-height", true);
		int minHeightBuffer = plugin.getConfig().getInt("safety.min-height-buffer", 2);
		if (rejectNearMinHeight && target.getBlockY() <= minY + minHeightBuffer) {
			return false;
		}

		Block feet = world.getBlockAt(
			target.getBlockX(),
			target.getBlockY(),
			target.getBlockZ());
		Block head = world.getBlockAt(
			target.getBlockX(),
			target.getBlockY() + 1,
			target.getBlockZ());
		Block below = world.getBlockAt(
			target.getBlockX(),
			target.getBlockY() - 1,
			target.getBlockZ());

		Set<Material> alwaysReject = getAlwaysRejectMaterials(plugin);

		if (isHazard(alwaysReject, feet.getType()) || isHazard(alwaysReject, head.getType())) {
			return false;
		}
		if (isHazard(alwaysReject, below.getType())) {
			return false;
		}

		// Check for suffocation
		if (!feet.isPassable()) {
			return false;
		}
		if (!head.isPassable()) {
			return false;
		}

		boolean requireGroundBelow = plugin
			.getConfig()
			.getBoolean("safety.require-ground-below", true);
		if (requireGroundBelow) {
			if (!below.getType().isSolid()) {
				return false;
			}
		}

		// Ensure there is ground within raytrace distance below
		int rayDist = plugin
			.getConfig()
			.getInt("safety.ground-raytrace-max-distance", 64);

		RayTraceResult hit = world.rayTraceBlocks(
			target.clone().add(0.5, 0.1, 0.5),
			new Vector(0, -1, 0),
			rayDist,
			FluidCollisionMode.NEVER,
			true);

		return !(hit == null || hit.getHitBlock() == null);
	}

	private static Set<Material> getAlwaysRejectMaterials(SafeBackPlugin plugin) {
		List<String> configuredNames = plugin
			.getConfig()
			.getStringList("safety.always-reject-materials");

		if (configuredNames.isEmpty()) {
			return DEFAULT_ALWAYS_REJECT;
		}

		Set<Material> configured = EnumSet.noneOf(Material.class);
		for (String name : configuredNames) {
			Material material = Material.matchMaterial(name);
			if (material != null) {
				configured.add(material);
			}
		}

		return configured.isEmpty() ? DEFAULT_ALWAYS_REJECT : configured;
	}

	private static boolean isHazard(Set<Material> alwaysReject, Material m) {
		if (m == null) {
			return true;
		}

		return alwaysReject.contains(m);
	}
}
