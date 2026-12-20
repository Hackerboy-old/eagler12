package net.optifine;

import java.util.IdentityHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.optifine.model.QuadBounds;

/**
 * Small helpers that replace methods OptiFine added to vanilla classes in 1.8,
 * so the connected textures code can stay close to the original.
 */
public class CtmCompat {

	private static IdentityHashMap<TextureAtlasSprite, Integer> spriteIndex = new IdentityHashMap<>();

	public static int getMetadata(IBlockState state) {
		return state.getBlock().getMetaFromState(state);
	}

	public static int getBlockId(IBlockState state) {
		return Block.getIdFromBlock(state.getBlock());
	}

	public static boolean isFullQuad(BakedQuad quad) {
		return new QuadBounds(quad.getVertexData()).isFullQuad(quad.getFace());
	}

	public static boolean isFaceQuad(BakedQuad quad) {
		return new QuadBounds(quad.getVertexData()).isFaceQuad(quad.getFace());
	}

	public static float midX(BakedQuad quad) {
		QuadBounds b = new QuadBounds(quad.getVertexData());
		return (b.getMaxX() + b.getMinX()) / 2.0F;
	}

	public static double midZ(BakedQuad quad) {
		QuadBounds b = new QuadBounds(quad.getVertexData());
		return (double) ((b.getMaxZ() + b.getMinZ()) / 2.0F);
	}

	/** Called after the block atlas is stitched; gives every sprite a stable index. */
	public static void setSprites(java.util.Collection<TextureAtlasSprite> sprites) {
		IdentityHashMap<TextureAtlasSprite, Integer> map = new IdentityHashMap<>();
		int i = 0;
		for (TextureAtlasSprite s : sprites) {
			map.put(s, i++);
		}
		spriteIndex = map;
	}

	public static int indexInMap(TextureAtlasSprite sprite) {
		Integer i = spriteIndex.get(sprite);
		return i == null ? -1 : i.intValue();
	}

	public static int countSprites() {
		return spriteIndex.size();
	}
}
