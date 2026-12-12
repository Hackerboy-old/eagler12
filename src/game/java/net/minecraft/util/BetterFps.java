package net.minecraft.util;

/**
 * Switches for the optimizations ported from BetterFps (by Guilherme Chaguri).
 */
public class BetterFps {

	/** Skip the translucent glow pass of beacon beams */
	public static boolean fastBeaconBeam = true;

	/** Hoppers skip the dropped-item search when the block above is a full block */
	public static boolean fastHopper = true;

	/** Merge nearby experience orbs into one entity (like Clumps) */
	public static boolean clumpXpOrbs = true;

	/** Try the last matched crafting recipe first (like FastWorkbench) */
	public static boolean fastCrafting = true;

	/** Mobs farther than this many blocks from every player and idle run their AI every other tick, 0 = off */
	public static int idleAiRange = 48;

}
