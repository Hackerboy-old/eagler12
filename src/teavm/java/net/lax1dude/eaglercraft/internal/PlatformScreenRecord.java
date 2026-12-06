package net.lax1dude.eaglercraft.internal;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.EnumSet;
import java.util.Set;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.browser.Window;
import org.teavm.jso.canvas.CanvasRenderingContext2D;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.EventListener;
import org.teavm.jso.dom.html.HTMLCanvasElement;
import org.teavm.jso.webaudio.MediaStream;

import net.lax1dude.eaglercraft.EaglercraftVersion;
import net.lax1dude.eaglercraft.internal.teavm.TeaVMUtils;
import net.lax1dude.eaglercraft.profile.EaglerProfile;
import net.lax1dude.eaglercraft.recording.EnumScreenRecordingCodec;

public class PlatformScreenRecord {
	private static final Set<EnumScreenRecordingCodec> supportedCodecs = EnumSet.noneOf(EnumScreenRecordingCodec.class);
	private static Window win;
	private static HTMLCanvasElement canvas;
	private static HTMLCanvasElement downscaleCanvas;
	private static CanvasRenderingContext2D downscaleCanvasCtx;
	private static boolean supported;
	private static boolean currentMicLock;
	private static float currentGameVolume = 1.0F;
	private static float currentMicVolume;
	private static long lastDownscaleFrameCaptured;
	private static long startTime;
	private static JSObject mediaRec;
	private static MediaStream recStream;
	private static MediaStream mic;
	private static ScreenRecordParameters currentParameters;
	private static boolean canMic = true;
	private static final SimpleDateFormat RECORDING_DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH-mm-ss");

	@JSBody(params = { "win", "canvas" }, script = "return !!win.MediaRecorder && typeof win.MediaRecorder.isTypeSupported === 'function' && typeof canvas.captureStream === 'function';")
	private static native boolean hasMediaRecorder(Window win, HTMLCanvasElement canvas);

	@JSBody(params = { "win", "mime" }, script = "return win.MediaRecorder.isTypeSupported(mime);")
	private static native boolean hasMediaCodec(Window win, String mime);

	static void initContext(Window window, HTMLCanvasElement gameCanvas) {
		win = window;
		canvas = gameCanvas;
		supportedCodecs.clear();
		try {
			supported = hasMediaRecorder(window, gameCanvas);
			if (supported) {
				for (EnumScreenRecordingCodec codec : EnumScreenRecordingCodec.values()) {
					if (hasMediaCodec(window, codec.mimeType)) {
						supportedCodecs.add(codec);
					}
				}
				supported = !supportedCodecs.isEmpty();
			}
		} catch (Throwable t) {
			supportedCodecs.clear();
			supported = false;
		}
	}

	static void captureFrameHook() {
		if (mediaRec == null || currentParameters == null || currentParameters.resolutionDivisor <= 1
				|| downscaleCanvas == null || downscaleCanvasCtx == null) {
			return;
		}
		if (currentParameters.captureFrameRate > 0) {
			long now = PlatformRuntime.steadyTimeMillis();
			if (now - lastDownscaleFrameCaptured < 1000L / currentParameters.captureFrameRate) {
				return;
			}
			lastDownscaleFrameCaptured = now;
		}
		float scale = (float) Math.sqrt(1.0 / Math.pow(2.0, currentParameters.resolutionDivisor - 1));
		int width = Math.max(1, (int) (PlatformInput.getWindowWidth() * scale));
		int height = Math.max(1, (int) (PlatformInput.getWindowHeight() * scale));
		if (downscaleCanvas.getWidth() != width || downscaleCanvas.getHeight() != height) {
			downscaleCanvas.setWidth(width);
			downscaleCanvas.setHeight(height);
		}
		downscaleCanvasCtx.drawImage(canvas, 0, 0, width, height);
	}

	public static boolean isSupported() {
		return supported;
	}

	public static boolean isCodecSupported(EnumScreenRecordingCodec codec) {
		return supportedCodecs.contains(codec);
	}

	public static void setGameVolume(float volume) {
		currentGameVolume = volume;
		if (PlatformAudio.gameRecGain != null) {
			PlatformAudio.gameRecGain.getGain().setValue(volume);
		}
	}

	public static void setMicrophoneVolume(float volume) {
		currentMicVolume = volume;
		if (PlatformAudio.micRecGain != null) {
			PlatformAudio.micRecGain.getGain().setValue(volume);
		}
	}

	@JSBody(params = {}, script = "return { alpha: false, desynchronized: true };")
	private static native JSObject canvasContextOptions();

	@JSBody(params = { "canvas", "fps", "audio" }, script = "var stream = fps <= 0 ? canvas.captureStream() : canvas.captureStream(fps); audio.getTracks().forEach(function(t) { stream.addTrack(t); }); return stream;")
	private static native MediaStream captureStream(HTMLCanvasElement canvas, int fps, MediaStream audio);

	@JSBody(params = { "stream" }, script = "if (stream && stream.getTracks) stream.getTracks().forEach(function(t) { try { t.stop(); } catch (e) {} });")
	private static native void stopTracks(MediaStream stream);

	@JSBody(params = { "stream", "codec", "videoBitrate", "audioBitrate" }, script = "return new MediaRecorder(stream, { mimeType: codec, videoBitsPerSecond: videoBitrate, audioBitsPerSecond: audioBitrate });")
	private static native JSObject createMediaRecorder(MediaStream stream, String codec, int videoBitrate,
			int audioBitrate);

	@JSBody(params = { "rec" }, script = "rec.start();")
	private static native void startRecorder(JSObject rec);

	@JSBody(params = { "rec" }, script = "rec.stop();")
	private static native void stopRecorder(JSObject rec);

	private interface DataAvailableEvent extends Event {
		@JSProperty
		JSObject getData();
	}

	private static final class RecordingEventListener implements EventListener<DataAvailableEvent> {
		private final ScreenRecordParameters params;

		private RecordingEventListener(ScreenRecordParameters params) {
			this.params = params;
		}

		@Override
		public void handleEvent(DataAvailableEvent event) {
			String name = EaglercraftVersion.projectOriginName + " Recording - " + EaglerProfile.getName()
					+ " - " + RECORDING_DATE_FORMAT.format(new Date(startTime)) + "." + params.codec.fileExt;
			String url = TeaVMUtils.getDataURL(event.getData());
			PlatformApplication.downloadURLWithNameTeaVM(name, url, () -> TeaVMUtils.freeDataURL(url));
		}
	}

	public static void startRecording(ScreenRecordParameters params) {
		if (!supported || params == null || params.codec == null || !isCodecSupported(params.codec)) {
			throw new IllegalStateException("Screen recording is not supported with the selected codec");
		}
		if (mediaRec != null) {
			throw new IllegalStateException("Already recording");
		}
		if (params.captureFrameRate <= 0 && (!PlatformInput.vsync || !PlatformInput.vsyncSupport)) {
			throw new IllegalStateException("Enable V-Sync or select a fixed recording frame rate");
		}
		if (params.resolutionDivisor > 1) {
			float scale = (float) Math.sqrt(1.0 / Math.pow(2.0, params.resolutionDivisor - 1));
			int width = Math.max(1, (int) (PlatformInput.getWindowWidth() * scale));
			int height = Math.max(1, (int) (PlatformInput.getWindowHeight() * scale));
			if (downscaleCanvas == null) {
				downscaleCanvas = (HTMLCanvasElement) win.getDocument().createElement("canvas");
				downscaleCanvasCtx = (CanvasRenderingContext2D) downscaleCanvas.getContext("2d", canvasContextOptions());
				if (downscaleCanvasCtx == null) {
					downscaleCanvas = null;
					throw new IllegalStateException("Could not create the recording downscale canvas");
				}
			}
			downscaleCanvas.setWidth(width);
			downscaleCanvas.setHeight(height);
		}
		currentMicLock = currentMicVolume <= 0.0F;
		JSObject recorder = null;
		try {
			MediaStream audio = PlatformAudio.initRecordingStream(currentGameVolume, currentMicVolume);
			recStream = captureStream(params.resolutionDivisor > 1 ? downscaleCanvas : canvas,
					Math.max(params.captureFrameRate, 0), audio);
			startTime = PlatformRuntime.steadyTimeMillis();
			recorder = createMediaRecorder(recStream, params.codec.mimeType, params.videoBitsPerSecond * 1000,
					params.audioBitsPerSecond * 1000);
			currentParameters = params;
			TeaVMUtils.addEventListener(recorder, "dataavailable", new RecordingEventListener(params));
			startRecorder(recorder);
			mediaRec = recorder;
		} catch (Throwable t) {
			if (recorder != null) {
				try {
					stopRecorder(recorder);
				} catch (Throwable ignored) {
				}
			}
			if (recStream != null) {
				stopTracks(recStream);
				recStream = null;
			}
			PlatformAudio.destroyRecordingStream();
			currentParameters = null;
			mediaRec = null;
			throw t;
		}
	}

	public static void endRecording() {
		if (mediaRec != null) {
			JSObject rec = mediaRec;
			mediaRec = null;
			try {
				stopRecorder(rec);
			} finally {
				if (recStream != null) {
					stopTracks(recStream);
					recStream = null;
				}
				PlatformAudio.destroyRecordingStream();
			}
		}
		currentParameters = null;
	}

	public static boolean isRecording() {
		return mediaRec != null;
	}

	public static boolean isMicVolumeLocked() {
		return mediaRec != null && currentMicLock;
	}

	public static boolean isVSyncLocked() {
		return mediaRec != null && currentParameters != null && currentParameters.captureFrameRate == -1;
	}

	@JSFunctor
	private interface MediaHandler extends JSObject {
		void onMedia(MediaStream stream);
	}

	@JSBody(params = { "callback" }, script = "if (navigator.mediaDevices && navigator.mediaDevices.getUserMedia) { navigator.mediaDevices.getUserMedia({ audio: true, video: false }).then(callback).catch(function(e) { console.error('Screen recording microphone permission failed', e); callback(null); }); } else { callback(null); }")
	private static native void requestMic(MediaHandler callback);

	@Async
	private static native MediaStream requestMicAsync();

	private static void requestMicAsync(AsyncCallback<MediaStream> callback) {
		requestMic(callback::complete);
	}

	static MediaStream getMic() {
		if (!canMic) {
			return null;
		}
		if (mic == null) {
			mic = requestMicAsync();
			if (mic == null) {
				canMic = false;
			}
		}
		return mic;
	}

	static void releaseMic() {
		if (mic != null) {
			stopTracks(mic);
			mic = null;
		}
		canMic = true;
	}
}
