package net.lax1dude.eaglercraft.recording;

import java.io.IOException;
import java.util.List;

import net.lax1dude.eaglercraft.HString;
import net.lax1dude.eaglercraft.internal.ScreenRecordParameters;
import net.lax1dude.eaglercraft.minecraft.GuiScreenGenericErrorMessage;
import net.lax1dude.eaglercraft.sp.gui.GuiSlider2;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.math.MathHelper;

public class GuiScreenRecordingSettings extends GuiScreen {
	private final GuiScreen parent;
	private GuiButton codecButton;
	private GuiButton recordButton;
	private GuiSlider2 resolutionSlider;
	private GuiSlider2 frameRateSlider;
	private GuiSlider2 videoBitrateSlider;
	private GuiSlider2 audioBitrateSlider;
	private GuiSlider2 gameVolumeSlider;
	private GuiSlider2 microphoneVolumeSlider;
	private boolean dirty;

	public GuiScreenRecordingSettings(GuiScreen parent) {
		this.parent = parent;
	}

	@Override
	public void initGui() {
		this.buttonList.clear();
		this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 6 + 168, I18n.format("gui.done")));
		this.buttonList.add(codecButton = new GuiButton(1, this.width / 2 - 155, this.height / 6 + 28, 150, 20, ""));
		this.buttonList.add(recordButton = new GuiButton(2, this.width / 2 + 5, this.height / 6 + 28, 150, 20, ""));
		this.buttonList.add(resolutionSlider = new GuiSlider2(3, this.width / 2 - 155, this.height / 6 + 64, 150, 20,
				(this.mc.gameSettings.screenRecordResolution - 1) / 3.0F, 1.0F) {
			@Override
			protected String updateDisplayString() {
				int level = (int) (this.sliderValue * 3.999F);
				return I18n.format("eaglercraft.options.screenRecording.videoResolution") + ": x"
						+ HString.format("%.2f", 1.0F / (int) Math.pow(2.0, level));
			}

			@Override
			protected void onChange() {
				mc.gameSettings.screenRecordResolution = 1 + (int) (this.sliderValue * 3.999F);
				dirty = true;
			}
		});
		this.buttonList.add(frameRateSlider = new GuiSlider2(4, this.width / 2 + 5, this.height / 6 + 64, 150, 20,
				(this.mc.gameSettings.screenRecordFPS < 9 ? 0.0F
						: (this.mc.gameSettings.screenRecordFPS - 9) / 51.0F),
				1.0F) {
			@Override
			protected String updateDisplayString() {
				int value = (int) (this.sliderValue * 51.999F);
				return I18n.format("eaglercraft.options.screenRecording.videoFPS") + ": "
						+ (value <= 0 ? I18n.format("eaglercraft.options.screenRecording.onVSync") : 9 + value);
			}

			@Override
			protected void onChange() {
				int value = (int) (this.sliderValue * 51.999F);
				mc.gameSettings.screenRecordFPS = value <= 0 ? -1 : 9 + value;
				dirty = true;
			}
		});
		this.buttonList.add(videoBitrateSlider = new GuiSlider2(5, this.width / 2 - 155, this.height / 6 + 98, 150, 20,
				MathHelper.sqrt(MathHelper.clamp((this.mc.gameSettings.screenRecordVideoBitrate - 250) / 19750.0F,
						0.0F, 1.0F)), 1.0F) {
			@Override
			protected String updateDisplayString() {
				return I18n.format("eaglercraft.options.screenRecording.videoBitrate") + ": "
						+ (250 + (int) (this.sliderValue * this.sliderValue * 19750.999F)) + "kbps";
			}

			@Override
			protected void onChange() {
				mc.gameSettings.screenRecordVideoBitrate = 250 + (int) (this.sliderValue * this.sliderValue * 19750.999F);
				dirty = true;
			}
		});
		this.buttonList.add(audioBitrateSlider = new GuiSlider2(6, this.width / 2 + 5, this.height / 6 + 98, 150, 20,
				MathHelper.sqrt(MathHelper.clamp((this.mc.gameSettings.screenRecordAudioBitrate - 24) / 232.0F,
						0.0F, 1.0F)), 1.0F) {
			@Override
			protected String updateDisplayString() {
				return I18n.format("eaglercraft.options.screenRecording.audioBitrate") + ": "
						+ (24 + (int) (this.sliderValue * this.sliderValue * 232.999F)) + "kbps";
			}

			@Override
			protected void onChange() {
				mc.gameSettings.screenRecordAudioBitrate = 24 + (int) (this.sliderValue * this.sliderValue * 232.999F);
				dirty = true;
			}
		});
		this.buttonList.add(gameVolumeSlider = new GuiSlider2(7, this.width / 2 - 155, this.height / 6 + 130, 150, 20,
				this.mc.gameSettings.screenRecordGameVolume, 1.0F) {
			@Override
			protected String updateDisplayString() {
				return I18n.format("eaglercraft.options.screenRecording.gameVolume") + ": "
						+ (int) (this.sliderValue * 100.999F) + "%";
			}

			@Override
			protected void onChange() {
				mc.gameSettings.screenRecordGameVolume = this.sliderValue;
				ScreenRecordingController.setGameVolume(this.sliderValue);
				dirty = true;
			}
		});
		this.buttonList.add(microphoneVolumeSlider = new GuiSlider2(8, this.width / 2 + 5, this.height / 6 + 130, 150, 20,
				this.mc.gameSettings.screenRecordMicVolume, 1.0F) {
			@Override
			protected String updateDisplayString() {
				return I18n.format("eaglercraft.options.screenRecording.microphoneVolume") + ": "
						+ (int) (this.sliderValue * 100.999F) + "%";
			}

			@Override
			protected void onChange() {
				mc.gameSettings.screenRecordMicVolume = this.sliderValue;
				ScreenRecordingController.setMicrophoneVolume(this.sliderValue);
				dirty = true;
			}
		});
		updateButtons();
	}

	private void updateButtons() {
		EnumScreenRecordingCodec codec = this.mc.gameSettings.screenRecordCodec;
		codecButton.displayString = I18n.format("eaglercraft.options.screenRecording.codec",
				codec == null ? I18n.format("eaglercraft.options.screenRecording.unsupported") : codec.name);
		boolean recording = ScreenRecordingController.isRecording();
		recordButton.displayString = I18n.format(recording ? "eaglercraft.options.screenRecording.stop"
				: "eaglercraft.options.screenRecording.start");
		codecButton.enabled = !recording && !ScreenRecordingController.codecs.isEmpty();
		resolutionSlider.enabled = !recording;
		frameRateSlider.enabled = !recording;
		videoBitrateSlider.enabled = !recording;
		audioBitrateSlider.enabled = !recording;
		microphoneVolumeSlider.enabled = !ScreenRecordingController.isMicVolumeLocked();
	}

	@Override
	protected void actionPerformed(GuiButton button) throws IOException {
		if (!button.enabled) {
			return;
		}
		if (button.id == 0) {
			this.mc.gameSettings.saveOptions();
			this.dirty = false;
			this.mc.displayGuiScreen(this.parent);
		} else if (button.id == 1) {
			List<EnumScreenRecordingCodec> codecs = ScreenRecordingController.simpleCodecsOrdered;
			if (!codecs.isEmpty()) {
				int index = codecs.indexOf(this.mc.gameSettings.screenRecordCodec);
				this.mc.gameSettings.screenRecordCodec = codecs.get((index + 1) % codecs.size());
				this.dirty = true;
				updateButtons();
			}
		} else if (button.id == 2) {
			try {
				if (ScreenRecordingController.isRecording()) {
					ScreenRecordingController.endRecording();
				} else {
					if (this.mc.gameSettings.screenRecordCodec == null) {
						this.mc.gameSettings.screenRecordCodec = ScreenRecordingController.getDefaultCodec();
					}
					ScreenRecordingController.startRecording(new ScreenRecordParameters(
							this.mc.gameSettings.screenRecordCodec, this.mc.gameSettings.screenRecordResolution,
							this.mc.gameSettings.screenRecordVideoBitrate, this.mc.gameSettings.screenRecordAudioBitrate,
							this.mc.gameSettings.screenRecordFPS));
				}
			} catch (Throwable t) {
				this.mc.displayGuiScreen(new GuiScreenGenericErrorMessage("eaglercraft.options.screenRecording.failed",
						t.getMessage() == null ? t.toString() : t.getMessage(), this));
			}
			updateButtons();
		}
	}

	@Override
	public void onGuiClosed() {
		if (this.dirty) {
			this.mc.gameSettings.saveOptions();
			this.dirty = false;
		}
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRendererObj, I18n.format("eaglercraft.options.screenRecording.title"), this.width / 2, 15,
				0xFFFFFF);
		String status = I18n.format("eaglercraft.options.screenRecording.status",
				I18n.format(ScreenRecordingController.isRecording() ? "eaglercraft.options.screenRecording.status.1"
						: "eaglercraft.options.screenRecording.status.0"));
		this.drawCenteredString(this.fontRendererObj, status, this.width / 2, this.height / 6 + 7,
				ScreenRecordingController.isRecording() ? 0x55FF55 : 0xFF5555);
		updateButtons();
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
