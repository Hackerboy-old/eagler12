package net.minecraft.client.renderer;

import net.lax1dude.eaglercraft.opengl.ext.dynamiclights.DynamicLightsStateManager;
import com.google.common.collect.Lists;
import java.util.List;

import net.lax1dude.eaglercraft.opengl.GlStateManager;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;

public abstract class ChunkRenderContainer {
	private double viewEntityX;
	private double viewEntityY;
	private double viewEntityZ;
	protected List<RenderChunk> renderChunks = Lists.<RenderChunk>newArrayListWithCapacity(17424);
	protected boolean initialized;

	public void initialize(double viewEntityXIn, double viewEntityYIn, double viewEntityZIn) {
		this.initialized = true;
		this.renderChunks.clear();
		this.viewEntityX = viewEntityXIn;
		this.viewEntityY = viewEntityYIn;
		this.viewEntityZ = viewEntityZIn;
	}

	public void preRenderChunk(RenderChunk renderChunkIn) {
		BlockPos blockpos = renderChunkIn.getPosition();
		GlStateManager.translate((float) ((double) blockpos.getX() - this.viewEntityX),
				(float) ((double) blockpos.getY() - this.viewEntityY),
				(float) ((double) blockpos.getZ() - this.viewEntityZ));
		if (DynamicLightsStateManager.isInDynamicLightsPass()) {
			float dlX = (float) (blockpos.getX() - (net.minecraft.util.math.MathHelper.floor(this.viewEntityX / 16.0) << 4));
			float dlY = (float) (blockpos.getY() - (net.minecraft.util.math.MathHelper.floor(this.viewEntityY / 16.0) << 4));
			float dlZ = (float) (blockpos.getZ() - (net.minecraft.util.math.MathHelper.floor(this.viewEntityZ / 16.0) << 4));
			DynamicLightsStateManager.reportForwardRenderObjectPosition((int) dlX, (int) dlY, (int) dlZ);
		}
	}

	public void addRenderChunk(RenderChunk renderChunkIn, BlockRenderLayer layer) {
		this.renderChunks.add(renderChunkIn);
	}

	public abstract void renderChunkLayer(BlockRenderLayer layer);
}
