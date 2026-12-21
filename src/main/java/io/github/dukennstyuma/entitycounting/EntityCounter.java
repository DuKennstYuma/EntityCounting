package io.github.dukennstyuma.entitycounting;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Counts the filtered entities the player can see. Runs a few times per second on the client tick and
 * keeps the latest result for the HUD and the /entcount status command.
 */
public final class EntityCounter {
	/** Entities farther away than this are never counted (in blocks). */
	public static final int MAX_DISTANCE = 128;
	private static final int UPDATE_INTERVAL_TICKS = 10;

	public record TypeCount(EntityType<?> type, int leashed, int inArea, int visible) {
	}

	public record Result(List<TypeCount> perType, int leashed, int inArea, int visible, boolean areaActive) {
		static final Result EMPTY = new Result(List.of(), 0, 0, 0, false);
	}

	private static Result latest = Result.EMPTY;
	private static int tickCounter;

	private EntityCounter() {
	}

	public static Result latest() {
		return latest;
	}

	public static void tick(Minecraft client) {
		if (client.player == null || client.level == null) {
			latest = Result.EMPTY;
			return;
		}
		if (++tickCounter >= UPDATE_INTERVAL_TICKS) {
			tickCounter = 0;
			latest = count(client.level, client.player, CountConfig.get());
		}
	}

	/** Recount right away, e.g. after the filter or area changed. */
	public static void refresh() {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null && client.level != null) {
			latest = count(client.level, client.player, CountConfig.get());
			tickCounter = 0;
		}
	}

	public static boolean matchesFilter(Entity entity, CountConfig config) {
		if (entity instanceof Player) {
			// Players are never counted.
			return false;
		}
		if (config.filter.isEmpty()) {
			return entity instanceof Mob;
		}
		return config.filter.contains(EntityType.getKey(entity.getType()).toString());
	}

	private static Result count(ClientLevel level, LocalPlayer player, CountConfig config) {
		Vec3 eye = player.getEyePosition();
		double maxDistSqr = (double) MAX_DISTANCE * MAX_DISTANCE;
		AreaCheck area = AreaCheck.of(config, level, player);

		Map<EntityType<?>, int[]> counts = new LinkedHashMap<>();
		int leashedTotal = 0;
		int areaTotal = 0;
		int visibleTotal = 0;

		for (Entity entity : level.entitiesForRendering()) {
			if (entity == player || entity.isRemoved() || !entity.isAlive() || entity.isInvisible()) {
				continue;
			}
			if (!matchesFilter(entity, config)) {
				continue;
			}
			if (entity.distanceToSqr(eye) > maxDistSqr) {
				continue;
			}
			if (!LineOfSight.canSee(level, eye, entity)) {
				continue;
			}

			boolean leashed = entity instanceof Leashable leashable && leashable.getLeashHolder() == player;
			boolean inArea = area != null && area.contains(entity);

			int[] c = counts.computeIfAbsent(entity.getType(), t -> new int[3]);
			c[2]++;
			visibleTotal++;
			if (leashed) {
				c[0]++;
				leashedTotal++;
			}
			if (inArea) {
				c[1]++;
				areaTotal++;
			}
		}

		List<TypeCount> perType = new ArrayList<>(counts.size());
		counts.forEach((type, c) -> perType.add(new TypeCount(type, c[0], c[1], c[2])));
		perType.sort(Comparator.comparingInt(TypeCount::visible).reversed());
		return new Result(Collections.unmodifiableList(perType), leashedTotal, areaTotal, visibleTotal, area != null);
	}

	/** The configured counting area, resolved for the current tick. */
	private record AreaCheck(Vec3 center, double radiusSqr, AABB box) {
		static AreaCheck of(CountConfig config, ClientLevel level, LocalPlayer player) {
			return switch (config.areaMode) {
				case OFF -> null;
				case RADIUS -> new AreaCheck(player.position(), (double) config.radius * config.radius, null);
				case BOX -> {
					if (config.boxPos1 == null || config.boxPos2 == null
							|| !level.dimension().identifier().toString().equals(config.boxDimension)) {
						yield null;
					}
					int[] a = config.boxPos1;
					int[] b = config.boxPos2;
					AABB box = new AABB(
							Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]),
							Math.max(a[0], b[0]) + 1, Math.max(a[1], b[1]) + 1, Math.max(a[2], b[2]) + 1);
					yield new AreaCheck(null, 0, box);
				}
			};
		}

		boolean contains(Entity entity) {
			if (box != null) {
				return box.contains(entity.position());
			}
			return entity.position().distanceToSqr(center) <= radiusSqr;
		}
	}
}
