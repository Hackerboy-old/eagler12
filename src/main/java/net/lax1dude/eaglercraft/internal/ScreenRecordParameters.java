package net.lax1dude.eaglercraft.internal;

import net.lax1dude.eaglercraft.recording.EnumScreenRecordingCodec;

public class ScreenRecordParameters {
	public final EnumScreenRecordingCodec codec;
	public final int resolutionDivisor;
	public final int videoBitsPerSecond;
	public final int audioBitsPerSecond;
	public final int captureFrameRate;

	public ScreenRecordParameters(EnumScreenRecordingCodec codec, int resolutionDivisor, int videoBitsPerSecond,
			int audioBitsPerSecond, int captureFrameRate) {
		this.codec = codec;
		this.resolutionDivisor = resolutionDivisor;
		this.videoBitsPerSecond = videoBitsPerSecond;
		this.audioBitsPerSecond = audioBitsPerSecond;
		this.captureFrameRate = captureFrameRate;
	}
}
