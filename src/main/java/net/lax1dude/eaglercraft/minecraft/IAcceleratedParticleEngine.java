package net.lax1dude.eaglercraft.minecraft;

/**
 * Batches simple camera-facing particles so they can be drawn with one
 * instanced draw call instead of four tessellator vertices each.
 */
public interface IAcceleratedParticleEngine {

	/**
	 * rotX..rotXZ are the five values passed to Particle.renderParticle, in order
	 * (rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ)
	 */
	void begin(float partialTicks, float rotX, float rotZ, float rotYZ, float rotXY, float rotXZ);

	void draw(float texCoordWidth, float texCoordHeight);

	void drawParticle(float posX, float posY, float posZ, int particleIndexX, int particleIndexY,
			int lightMapData, int texSize, float particleSize, float r, float g, float b, float a);

}
