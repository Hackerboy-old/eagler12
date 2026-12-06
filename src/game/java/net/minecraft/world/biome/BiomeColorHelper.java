package net.minecraft.world.biome;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public class BiomeColorHelper {
	private static final BiomeColorHelper.ColorResolver GRASS_COLOR = new BiomeColorHelper.ColorResolver() {
		public int getColorAtPos(Biome biome, BlockPos blockPosition) {
			return biome.getGrassColorAtPos(blockPosition);
		}
	};
	private static final BiomeColorHelper.ColorResolver FOLIAGE_COLOR = new BiomeColorHelper.ColorResolver() {
		public int getColorAtPos(Biome biome, BlockPos blockPosition) {
			return biome.getFoliageColorAtPos(blockPosition);
		}
	};
	private static final BiomeColorHelper.ColorResolver WATER_COLOR = new BiomeColorHelper.ColorResolver() {
		public int getColorAtPos(Biome biome, BlockPos blockPosition) {
			return biome.getWaterColor();
		}
	};

	private static int getColorAtPos(IBlockAccess blockAccess, BlockPos pos,
			BiomeColorHelper.ColorResolver colorResolver) {
		int i = 0;
		int j = 0;
		int k = 0;
		int radius = 1;
		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft != null && minecraft.gameSettings != null) {
			radius = minecraft.gameSettings.biomeBlendRadius;
		}
		if (radius < 0) radius = 0;
		if (radius > 7) radius = 7;
		int count = 0;
		BlockPos mutable = new BlockPos(0, pos.getY(), 0);
		for (int dz = -radius; dz <= radius; ++dz) {
			for (int dx = -radius; dx <= radius; ++dx) {
				mutable.setPos(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
				int l = colorResolver.getColorAtPos(blockAccess.getBiome(mutable), mutable);
			i += (l & 16711680) >> 16;
			j += (l & 65280) >> 8;
			k += l & 255;
				++count;
			}
		}
		return (i / count & 255) << 16 | (j / count & 255) << 8 | k / count & 255;
	}

	public static int getGrassColorAtPos(IBlockAccess blockAccess, BlockPos pos) {
		return getColorAtPos(blockAccess, pos, GRASS_COLOR);
	}

	public static int getFoliageColorAtPos(IBlockAccess blockAccess, BlockPos pos) {
		return getColorAtPos(blockAccess, pos, FOLIAGE_COLOR);
	}

	public static int getWaterColorAtPos(IBlockAccess blockAccess, BlockPos pos) {
		return getColorAtPos(blockAccess, pos, WATER_COLOR);
	}

	interface ColorResolver {
		int getColorAtPos(Biome biome, BlockPos blockPosition);
	}
}
