package net.minecraft.client.gui;

import java.io.IOException;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.GameSettings;

/**
 * Switches for the performance optimizations
 */
public class GuiScreenPerformanceSettings extends GuiScreen {

	private static final int[] IDLE_AI_RANGES = new int[] { 0, 32, 48, 64, 96 };

	private final GuiScreen parentScreen;
	private final GameSettings settings;

	public GuiScreenPerformanceSettings(GuiScreen parentScreen, GameSettings settings) {
		this.parentScreen = parentScreen;
		this.settings = settings;
	}

	public void initGui() {
		this.buttonList.clear();
		int x = this.width / 2 - 100;
		int y = this.height / 6 + 8;
		for (int i = 0; i < 8; ++i) {
			this.buttonList.add(new GuiButton(i, x, y + i * 22, 200, 20, label(i)));
		}
		this.buttonList.add(new GuiButton(8, x, this.height - 27, 120, 20, label(8)));
		this.buttonList.add(new GuiButton(200, x + 124, this.height - 27, 76, 20, I18n.format("gui.done")));
	}

	private static String onOff(boolean b) {
		return b ? I18n.format("options.on") : I18n.format("options.off");
	}

	private String label(int id) {
		switch (id) {
		case 0:
			return I18n.format("eaglercraft.options.acceleratedParticlesOF") + ": " + onOff(settings.acceleratedParticlesOF);
		case 1:
			return I18n.format("eaglercraft.options.fastSortOF") + ": " + onOff(settings.fastSortOF);
		case 2:
			return I18n.format("eaglercraft.options.fastBeaconBeamOF") + ": " + onOff(settings.fastBeaconBeamOF);
		case 3:
			return I18n.format("eaglercraft.options.fastHopperOF") + ": " + onOff(settings.fastHopperOF);
		case 4:
			return I18n.format("eaglercraft.options.clumpXpOrbsOF") + ": " + onOff(settings.clumpXpOrbsOF);
		case 5:
			return I18n.format("eaglercraft.options.fastCraftingOF") + ": " + onOff(settings.fastCraftingOF);
		case 6:
			return I18n.format("eaglercraft.options.idleAiRangeOF") + ": "
					+ (settings.idleAiRangeOF <= 0 ? I18n.format("options.off") : settings.idleAiRangeOF + "");
		case 7:
			return I18n.format("eaglercraft.options.entityCullingOF") + ": " + onOff(settings.entityCullingOF);
		case 8:
			return I18n.format("eaglercraft.options.lowMemoryPresetOF");
		default:
			return I18n.format("eaglercraft.options.performanceNote");
		}
	}

	/**
	 * One click set of the settings that hold the most memory (loaded chunks, GPU buffers, particles)
	 */
	private void applyLowMemoryPreset() {
		settings.renderDistanceChunks = Math.min(settings.renderDistanceChunks, 3);
		settings.particleSetting = 2;
		settings.fancyGraphics = false;
		settings.clouds = 0;
		settings.entityShadows = false;
		settings.enableDynamicLights = false;
		settings.biomeBlendRadius = Math.min(settings.biomeBlendRadius, 1);
		settings.acceleratedParticlesOF = true;
		settings.saveOptions();
		if (this.mc.renderGlobal != null) {
			this.mc.renderGlobal.loadRenderers();
		}
	}

	protected void actionPerformed(GuiButton button) throws IOException {
		if (!button.enabled) {
			return;
		}
		switch (button.id) {
		case 0:
			settings.acceleratedParticlesOF = !settings.acceleratedParticlesOF;
			break;
		case 1:
			settings.fastSortOF = !settings.fastSortOF;
			break;
		case 2:
			settings.fastBeaconBeamOF = !settings.fastBeaconBeamOF;
			break;
		case 3:
			settings.fastHopperOF = !settings.fastHopperOF;
			break;
		case 4:
			settings.clumpXpOrbsOF = !settings.clumpXpOrbsOF;
			break;
		case 5:
			settings.fastCraftingOF = !settings.fastCraftingOF;
			break;
		case 6: {
			int next = 0;
			for (int i = 0; i < IDLE_AI_RANGES.length; ++i) {
				if (IDLE_AI_RANGES[i] == settings.idleAiRangeOF) {
					next = (i + 1) % IDLE_AI_RANGES.length;
					break;
				}
			}
			settings.idleAiRangeOF = IDLE_AI_RANGES[next];
			break;
		}
		case 7:
			settings.entityCullingOF = !settings.entityCullingOF;
			break;
		case 8:
			applyLowMemoryPreset();
			break;
		case 200:
			settings.saveOptions();
			this.mc.displayGuiScreen(this.parentScreen);
			return;
		default:
			return;
		}
		settings.applyPerformanceSettings();
		button.displayString = label(button.id);
	}

	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == 1) {
			settings.saveOptions();
		}
		super.keyTyped(typedChar, keyCode);
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, I18n.format("eaglercraft.options.performanceTitle"), this.width / 2, 15, 16777215);
		this.drawCenteredString(this.fontRendererObj, I18n.format("eaglercraft.options.performanceNote"), this.width / 2,
				this.height / 6 - 8, 10526880);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

}
