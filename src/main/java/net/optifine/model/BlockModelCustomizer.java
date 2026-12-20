package net.optifine.model;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.optifine.Config;
import net.optifine.ConnectedTextures;
import net.optifine.render.RenderEnv;

public class BlockModelCustomizer {

	/**
	 * Replaces the quads of one face with connected-texture variants. Returns the
	 * same list instance when nothing changed.
	 */
	public static List<BakedQuad> getRenderQuads(List<BakedQuad> quads, IBlockAccess worldIn, IBlockState stateIn,
			BlockPos posIn, EnumFacing enumfacing, BlockRenderLayer layer, long rand, RenderEnv renderEnv) {
		if (quads.isEmpty() || !Config.isConnectedTextures()) {
			return quads;
		}

		List<BakedQuad> list = null;

		for (int i = 0; i < quads.size(); ++i) {
			BakedQuad quad = quads.get(i);
			BakedQuad[] result = ConnectedTextures.getConnectedTexture(worldIn, stateIn, posIn, quad, renderEnv);

			if (list == null) {
				if (result.length == 1 && result[0] == quad) {
					continue;
				}
				list = new ArrayList<BakedQuad>(quads.size() + 2);
				for (int j = 0; j < i; ++j) {
					list.add(quads.get(j));
				}
			}

			for (int j = 0; j < result.length; ++j) {
				list.add(result[j]);
			}
		}

		return list == null ? quads : list;
	}
}
