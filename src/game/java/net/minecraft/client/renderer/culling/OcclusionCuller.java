package net.minecraft.client.renderer.culling;

/**
 * Walks a straight line through the block grid and reports whether an opaque block is in the way.
 */
public final class OcclusionCuller {

	/**
	 * Answers whether the block at a position is a full opaque cube. Blocks in unloaded chunks must
	 * answer false so that nothing gets hidden because of missing data.
	 */
	public interface OpacityGrid {
		boolean isOpaque(int x, int y, int z);
	}

	private OcclusionCuller() {
	}

	private static int floor(double value) {
		int i = (int) value;
		return value < (double) i ? i - 1 : i;
	}

	/**
	 * Returns true if an opaque block lies on the line from the first point to the second point. The
	 * blocks holding either end point are never tested, so a camera or a target inside a block does
	 * not count as hidden.
	 */
	public static boolean isOccluded(OpacityGrid grid, double x0, double y0, double z0, double x1, double y1,
			double z1) {
		int vx = floor(x0);
		int vy = floor(y0);
		int vz = floor(z0);
		int ex = floor(x1);
		int ey = floor(y1);
		int ez = floor(z1);

		if (vx == ex && vy == ey && vz == ez) {
			return false;
		}

		double dx = x1 - x0;
		double dy = y1 - y0;
		double dz = z1 - z0;

		int sx = dx > 0.0D ? 1 : (dx < 0.0D ? -1 : 0);
		int sy = dy > 0.0D ? 1 : (dy < 0.0D ? -1 : 0);
		int sz = dz > 0.0D ? 1 : (dz < 0.0D ? -1 : 0);

		// distances along the line (0 at the start, 1 at the end) between block boundaries
		double tdx = sx == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(dx);
		double tdy = sy == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(dy);
		double tdz = sz == 0 ? Double.POSITIVE_INFINITY : 1.0D / Math.abs(dz);

		double tmx = sx > 0 ? ((double) (vx + 1) - x0) * tdx : (sx < 0 ? (x0 - (double) vx) * tdx : Double.POSITIVE_INFINITY);
		double tmy = sy > 0 ? ((double) (vy + 1) - y0) * tdy : (sy < 0 ? (y0 - (double) vy) * tdy : Double.POSITIVE_INFINITY);
		double tmz = sz > 0 ? ((double) (vz + 1) - z0) * tdz : (sz < 0 ? (z0 - (double) vz) * tdz : Double.POSITIVE_INFINITY);

		int maxSteps = Math.abs(ex - vx) + Math.abs(ey - vy) + Math.abs(ez - vz) + 2;

		for (int i = 0; i < maxSteps; ++i) {
			double t;
			if (tmx < tmy) {
				if (tmx < tmz) {
					vx += sx;
					t = tmx;
					tmx += tdx;
				} else {
					vz += sz;
					t = tmz;
					tmz += tdz;
				}
			} else if (tmy < tmz) {
				vy += sy;
				t = tmy;
				tmy += tdy;
			} else {
				vz += sz;
				t = tmz;
				tmz += tdz;
			}

			if (t > 1.0D) {
				return false;
			}

			if (vx == ex && vy == ey && vz == ez) {
				return false;
			}

			if (grid.isOpaque(vx, vy, vz)) {
				return true;
			}
		}

		return false;
	}

}
