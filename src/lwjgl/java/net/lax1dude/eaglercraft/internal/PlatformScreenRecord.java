package net.lax1dude.eaglercraft.internal;

import net.lax1dude.eaglercraft.recording.EnumScreenRecordingCodec;

public class PlatformScreenRecord {
	public static boolean isSupported() {
		return false;
	}

	public static boolean isCodecSupported(EnumScreenRecordingCodec codec) {
		return false;
	}

	public static void setGameVolume(float volume) {
	}

	public static void setMicrophoneVolume(float volume) {
	}

	public static void startRecording(ScreenRecordParameters params) {
		throw new IllegalStateException("Screen recording is not supported on this platform");
	}

	public static void endRecording() {
	}

	public static boolean isRecording() {
		return false;
	}

	public static boolean isMicVolumeLocked() {
		return false;
	}

	public static boolean isVSyncLocked() {
		return false;
	}
}
