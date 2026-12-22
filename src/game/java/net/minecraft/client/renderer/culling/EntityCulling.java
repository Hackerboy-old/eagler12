package net.minecraft.client.renderer.culling;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Skips drawing entities that are hidden behind solid terrain. The chunk visibility check in
 * RenderGlobal already drops entities in chunks that cannot be seen, this also handles entities that sit
 * inside a visible chunk but behind a wall or a hill.
 *
 * The test is cautious: an entity counts as hidden only if every sample line from the camera to it is
 * blocked by a full opaque block. Results are cached per entity, hidden entities are re-checked quickly
 * so they do not pop in late, and the number of lines checked per frame is limited.
 */
public final class EntityCulling implements OcclusionCuller.OpacityGrid {

	private static final double MIN_DISTANCE_SQ = 6.0D * 6.0D;
	private static final double MAX_DISTANCE_SQ = 48.0D * 48.0D;
	private static final double MAX_SIZE = 3.5D;
	private static final int RECHECK_VISIBLE_FRAMES = 6;
	private static final int RECHECK_HIDDEN_FRAMES = 2;
	private static final int MAX_LINES_PER_FRAME = 96;

	private World world;
	private final BlockPos pos = new BlockPos();
	private int frame = 0;
	private int linesLeft = 0;
	private double camX;
	private double camY;
	private double camZ;

	public void beginFrame(World worldIn, double x, double y, double z) {
		this.world = worldIn;
		this.camX = x;
		this.camY = y;
		this.camZ = z;
		++this.frame;
		this.linesLeft = MAX_LINES_PER_FRAME;
	}

	public boolean isOpaque(int x, int y, int z) {
		return this.world.getBlockState(this.pos.setPos(x, y, z)).isOpaqueCube();
	}

	/**
	 * Returns true when the entity should not be drawn this frame.
	 */
	public boolean isHidden(Entity entity) {
		if (entity.ignoreFrustumCheck || entity instanceof EntityPlayer || entity instanceof EntityHanging
				|| entity.isBeingRidden() || entity.isRiding() || entity.isGlowing()
				|| entity.getAlwaysRenderNameTag()) {
			return false;
		}

		AxisAlignedBB bb = entity.getEntityBoundingBox();
		double w = bb.maxX - bb.minX;
		double h = bb.maxY - bb.minY;
		double d = bb.maxZ - bb.minZ;

		if (w > MAX_SIZE || h > MAX_SIZE || d > MAX_SIZE) {
			return false;
		}

		double cx = bb.minX + w * 0.5D;
		double cy = bb.minY + h * 0.5D;
		double cz = bb.minZ + d * 0.5D;
		double dx = cx - this.camX;
		double dy = cy - this.camY;
		double dz = cz - this.camZ;
		double distSq = dx * dx + dy * dy + dz * dz;

		if (distSq < MIN_DISTANCE_SQ || distSq > MAX_DISTANCE_SQ) {
			entity.cullHidden = false;
			return false;
		}

		int age = this.frame - entity.cullCheckFrame;
		if (age < (entity.cullHidden ? RECHECK_HIDDEN_FRAMES : RECHECK_VISIBLE_FRAMES)) {
			return entity.cullHidden;
		}

		if (this.linesLeft <= 0) {
			return entity.cullHidden;
		}

		entity.cullCheckFrame = this.frame;
		entity.cullHidden = !this.isAnyPointVisible(bb, w, h, d, cx, cy, cz);
		return entity.cullHidden;
	}

	private boolean isAnyPointVisible(AxisAlignedBB bb, double w, double h, double d, double cx, double cy,
			double cz) {
		if (this.lineClear(cx, cy, cz)) {
			return true;
		}

		if (w <= 0.6D && h <= 0.6D && d <= 0.6D) {
			return false;
		}

		double sideX = w * 0.45D;
		double sideZ = d * 0.45D;

		return this.lineClear(cx, bb.maxY - 0.05D, cz) || this.lineClear(cx, bb.minY + 0.05D, cz)
				|| this.lineClear(cx + sideX, cy, cz + sideZ) || this.lineClear(cx - sideX, cy, cz + sideZ)
				|| this.lineClear(cx + sideX, cy, cz - sideZ) || this.lineClear(cx - sideX, cy, cz - sideZ);
	}

	private boolean lineClear(double x, double y, double z) {
		--this.linesLeft;
		return !OcclusionCuller.isOccluded(this, this.camX, this.camY, this.camZ, x, y, z);
	}

}
