package net.lax1dude.eaglercraft.recording;

public enum EnumScreenRecordingCodec {
	CODEC_WEBM_VP8_OPUS("WebM (VP8, Opus)", "webm", "video/webm;codecs=\"vp8,opus\"", false),
	CODEC_WEBM_GENERIC("WebM (Default)", "webm", "video/webm", false),
	CODEC_MP4_H264_AAC("MP4 (H.264, AAC)", "mp4", "video/mp4;codecs=\"avc1.42E01E,mp4a.40.2\"", false),
	CODEC_MP4_GENERIC("MP4 (Default)", "mp4", "video/mp4", false);

	public static final EnumScreenRecordingCodec[] preferred_codec_order = values();

	public final String name;
	public final String fileExt;
	public final String container;
	public final String mimeType;
	public final boolean advanced;

	private EnumScreenRecordingCodec(String name, String fileExt, String mimeType, boolean advanced) {
		this.name = name;
		this.fileExt = fileExt;
		this.mimeType = mimeType;
		this.container = mimeType.substring(0, mimeType.indexOf(';') < 0 ? mimeType.length() : mimeType.indexOf(';'));
		this.advanced = advanced;
	}
}
