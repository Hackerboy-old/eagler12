package net.lax1dude.eaglercraft.minecraft;

import net.lax1dude.eaglercraft.opengl.InstancedParticleRenderer;

public class AcceleratedEffectRenderer implements IAcceleratedParticleEngine {

	// particle half-sizes are stored in 1/64 block units (one unsigned byte)
	private static final float SIZE_UNITS = 64.0f;

	private float partialTicks;

	private float p1, p2, p3, p4, p5;

	@Override
	public void begin(float partialTicks, float rotX, float rotZ, float rotYZ, float rotXY, float rotXZ) {
		this.partialTicks = partialTicks;
		this.p1 = rotX;
		this.p2 = rotZ;
		this.p3 = rotYZ;
		this.p4 = rotXY;
		this.p5 = rotXZ;
		InstancedParticleRenderer.begin();
	}

	@Override
	public void draw(float texCoordWidth, float texCoordHeight) {
		InstancedParticleRenderer.render(texCoordWidth, texCoordHeight, 1.0f / SIZE_UNITS, p1, p2, p3, p4, p5);
	}

	@Override
	public void drawParticle(float posX, float posY, float posZ, int particleIndexX, int particleIndexY,
			int lightMapData, int texSize, float particleSize, float r, float g, float b, float a) {
		int size = (int) (particleSize * SIZE_UNITS + 0.5f);
		if (size > 255) {
			size = 255;
		}
		InstancedParticleRenderer.appendParticle(posX, posY, posZ, particleIndexX, particleIndexY, lightMapData & 0xFF,
				(lightMapData >>> 16) & 0xFF, size, texSize, r, g, b, a);
	}

}
