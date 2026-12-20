package net.optifine.model;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.BlockPartFace;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ModelRotation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.lax1dude.eaglercraft.vector.Vector3f;

public class BlockModelUtils {
	private static final FaceBakery FACE_BAKERY = new FaceBakery();

	public static BakedQuad makeBakedQuad(EnumFacing facing, TextureAtlasSprite sprite, int tintIndex) {
		Vector3f from = new Vector3f(0.0F, 0.0F, 0.0F);
		Vector3f to = new Vector3f(16.0F, 16.0F, 16.0F);
		BlockFaceUV uv = new BlockFaceUV(new float[] { 0.0F, 0.0F, 16.0F, 16.0F }, 0);
		BlockPartFace face = new BlockPartFace(facing, tintIndex, "#" + facing.getName(), uv);
		return FACE_BAKERY.makeBakedQuad(from, to, face, sprite, facing, ModelRotation.X0_Y0, null, false, true);
	}
}
