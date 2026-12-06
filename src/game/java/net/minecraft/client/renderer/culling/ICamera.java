package net.minecraft.client.renderer.culling;

import net.minecraft.util.math.AxisAlignedBB;

public interface ICamera {
	/**
	 * Returns true if the bounding box is inside all 6 clipping planes, otherwise
	 * returns false.
	 */
	boolean isBoundingBoxInFrustum(AxisAlignedBB p_78546_1_);
	boolean isBoxInFrustum(double minX, double minY, double minZ, double maxX, double maxY, double maxZ);

	void setPosition(double p_78547_1_, double p_78547_3_, double p_78547_5_);
}
