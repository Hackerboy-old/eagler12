package net.optifine;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

/**
 * Random entity textures for resource packs. A pack can ship extra skins for an entity texture by adding
 * numbered copies next to it, for example <code>textures/entity/pig/pig2.png</code>,
 * <code>pig3.png</code> and so on, or the same files under <code>optifine/random/entity/pig/</code>.
 * Each entity keeps the skin it was given, chosen from its unique id, so it never changes while playing.
 */
public class RandomEntities {

	private static final String TEXTURE_PREFIX = "textures/entity/";
	private static final String RANDOM_PREFIX = "optifine/random/entity/";
	private static final int MAX_VARIANTS = 128;
	private static final ResourceLocation[] NONE = new ResourceLocation[0];

	private static final Map<ResourceLocation, ResourceLocation[]> variants = new HashMap<ResourceLocation, ResourceLocation[]>();

	/**
	 * Returns the texture this entity should use in place of the given one.
	 */
	public static ResourceLocation getTexture(ResourceLocation base, Entity entity) {
		if (base == null || entity == null || entity instanceof EntityPlayer) {
			return base;
		}

		ResourceLocation[] list = variants.get(base);

		if (list == null) {
			list = findVariants(base);
			variants.put(base, list);
		}

		if (list.length == 0) {
			return base;
		}

		return list[pickIndex(entity.getUniqueID().getLeastSignificantBits(), list.length)];
	}

	/**
	 * Forgets what was found, called when resource packs change.
	 */
	public static void update() {
		variants.clear();
	}

	static int pickIndex(long idBits, int count) {
		return (int) ((idBits & 0x7FFFFFFFL) % (long) count);
	}

	/**
	 * The paths a numbered copy of the texture may have, or null if the texture is not an entity texture.
	 */
	static String[] candidatePaths(String path, int number) {
		if (!path.startsWith(TEXTURE_PREFIX) || !path.endsWith(".png")) {
			return null;
		}

		String stem = path.substring(0, path.length() - 4);
		String suffix = number + ".png";
		return new String[] { stem + suffix, RANDOM_PREFIX + stem.substring(TEXTURE_PREFIX.length()) + suffix };
	}

	private static ResourceLocation[] findVariants(ResourceLocation base) {
		if (candidatePaths(base.getResourcePath(), 2) == null) {
			return NONE;
		}

		ResourceLocation[] found = new ResourceLocation[MAX_VARIANTS];
		int count = 0;
		found[count++] = base;

		for (int number = 2; number < MAX_VARIANTS; ++number) {
			ResourceLocation next = null;

			for (String path : candidatePaths(base.getResourcePath(), number)) {
				ResourceLocation candidate = new ResourceLocation(base.getResourceDomain(), path);

				if (Config.hasResource(candidate)) {
					next = candidate;
					break;
				}
			}

			if (next == null) {
				break;
			}

			found[count++] = next;
		}

		if (count < 2) {
			return NONE;
		}

		ResourceLocation[] result = new ResourceLocation[count];
		System.arraycopy(found, 0, result, 0, count);
		return result;
	}

}
