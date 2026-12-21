package io.github.dukennstyuma.entitycounting;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Decides whether the player can actually see an entity.
 *
 * <p>A ray is cast from the player's eyes to a few points on the entity. Every block that blocks
 * vision (stone, dirt, wood, ...) stops the ray. Blocks you can look through, such as glass, leaves,
 * fences, iron bars or water, do not. The entity counts as visible if at least one ray gets through.
 * Entities that are hidden behind walls are therefore never counted.
 */
public final class LineOfSight {
	private LineOfSight() {
	}

	public static boolean canSee(Level level, Vec3 eye, Entity target) {
		AABB box = target.getBoundingBox();
		Vec3 center = box.getCenter();
		Vec3[] points = {
				target.getEyePosition(),
				center,
				new Vec3(center.x, box.minY + 0.1, center.z),
		};
		for (Vec3 point : points) {
			if (!isBlocked(level, eye, point)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Walks through every block the line from {@code from} to {@code to} passes (3D DDA) and checks
	 * whether one of them is opaque and its shape actually intersects the line.
	 */
	static boolean isBlocked(Level level, Vec3 from, Vec3 to) {
		double dx = to.x - from.x;
		double dy = to.y - from.y;
		double dz = to.z - from.z;

		int x = Mth.floor(from.x);
		int y = Mth.floor(from.y);
		int z = Mth.floor(from.z);
		int endX = Mth.floor(to.x);
		int endY = Mth.floor(to.y);
		int endZ = Mth.floor(to.z);

		int stepX = (int) Math.signum(dx);
		int stepY = (int) Math.signum(dy);
		int stepZ = (int) Math.signum(dz);

		double tDeltaX = stepX == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dx);
		double tDeltaY = stepY == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dy);
		double tDeltaZ = stepZ == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dz);

		double tMaxX = stepX == 0 ? Double.MAX_VALUE : tDeltaX * (stepX > 0 ? (x + 1 - from.x) : (from.x - x));
		double tMaxY = stepY == 0 ? Double.MAX_VALUE : tDeltaY * (stepY > 0 ? (y + 1 - from.y) : (from.y - y));
		double tMaxZ = stepZ == 0 ? Double.MAX_VALUE : tDeltaZ * (stepZ > 0 ? (z + 1 - from.z) : (from.z - z));

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		// Upper bound on visited blocks, only as a safety net against endless loops.
		int maxSteps = Math.abs(endX - x) + Math.abs(endY - y) + Math.abs(endZ - z) + 1;

		for (int i = 0; i <= maxSteps; i++) {
			pos.set(x, y, z);
			if (blocksVision(level, pos, from, to)) {
				return true;
			}
			if (x == endX && y == endY && z == endZ) {
				return false;
			}
			if (tMaxX < tMaxY && tMaxX < tMaxZ) {
				x += stepX;
				tMaxX += tDeltaX;
			} else if (tMaxY < tMaxZ) {
				y += stepY;
				tMaxY += tDeltaY;
			} else {
				z += stepZ;
				tMaxZ += tDeltaZ;
			}
		}
		return false;
	}

	private static boolean blocksVision(Level level, BlockPos pos, Vec3 from, Vec3 to) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || !state.canOcclude()) {
			// Air and see-through blocks (glass, leaves, fences, bars, ...) never block vision.
			return false;
		}
		VoxelShape shape = state.getOcclusionShape();
		if (shape.isEmpty()) {
			return false;
		}
		return shape.clip(from, to, pos) != null;
	}
}
