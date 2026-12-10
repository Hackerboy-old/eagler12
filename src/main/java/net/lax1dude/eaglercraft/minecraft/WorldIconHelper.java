package net.lax1dude.eaglercraft.minecraft;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.CRC32;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.lax1dude.eaglercraft.EagRuntime;
import net.lax1dude.eaglercraft.EaglerZLIB;
import net.lax1dude.eaglercraft.internal.buffer.ByteBuffer;
import net.lax1dude.eaglercraft.internal.vfs2.VFile2;
import net.lax1dude.eaglercraft.opengl.EaglercraftGPU;
import net.lax1dude.eaglercraft.opengl.RealOpenGLEnums;

/**
 * Captures the current frame as a 64x64 thumbnail and writes it to a world's
 * icon.png, which the world list already displays.
 */
public class WorldIconHelper {

	private static final Logger logger = LogManager.getLogger("WorldIconHelper");

	public static final int ICON_SIZE = 64;

	/**
	 * Reads the bound framebuffer, crops the centre square, and scales it down.
	 * Returns packed RGB pixels (0xRRGGBB), or null if the frame is unusable.
	 */
	public static int[] captureIconPixels(int width, int height) {
		if (width < ICON_SIZE || height < ICON_SIZE) {
			return null;
		}
		ByteBuffer buf = EagRuntime.allocateByteBuffer(width * height * 4);
		try {
			EaglercraftGPU.glReadPixels(0, 0, width, height, RealOpenGLEnums.GL_RGBA,
					RealOpenGLEnums.GL_UNSIGNED_BYTE, buf);
			byte[] raw = new byte[width * height * 4];
			buf.clear();
			buf.get(raw);
			return downsample(raw, width, height);
		} finally {
			EagRuntime.freeByteBuffer(buf);
		}
	}

	/**
	 * raw is bottom-up RGBA, as returned by glReadPixels
	 */
	static int[] downsample(byte[] raw, int width, int height) {
		int side = Math.min(width, height);
		int offX = (width - side) / 2;
		int offY = (height - side) / 2;
		int[] out = new int[ICON_SIZE * ICON_SIZE];
		for (int oy = 0; oy < ICON_SIZE; ++oy) {
			int y0 = oy * side / ICON_SIZE;
			int y1 = Math.max(y0 + 1, (oy + 1) * side / ICON_SIZE);
			for (int ox = 0; ox < ICON_SIZE; ++ox) {
				int x0 = ox * side / ICON_SIZE;
				int x1 = Math.max(x0 + 1, (ox + 1) * side / ICON_SIZE);
				int r = 0, g = 0, b = 0, n = 0;
				for (int y = y0; y < y1; ++y) {
					// flip vertically: GL row 0 is the bottom of the screen
					int row = height - 1 - (offY + y);
					for (int x = x0; x < x1; ++x) {
						int p = (row * width + offX + x) * 4;
						r += raw[p] & 0xFF;
						g += raw[p + 1] & 0xFF;
						b += raw[p + 2] & 0xFF;
						++n;
					}
				}
				out[oy * ICON_SIZE + ox] = ((r / n) << 16) | ((g / n) << 8) | (b / n);
			}
		}
		return out;
	}

	public static boolean isBlank(int[] rgb) {
		int first = rgb[0];
		for (int i = 1; i < rgb.length; ++i) {
			if (rgb[i] != first) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Encodes packed RGB pixels as an 8-bit truecolour PNG
	 */
	public static byte[] encodePNG(int[] rgb, int width, int height) throws IOException {
		ByteArrayOutputStream raw = new ByteArrayOutputStream(height * (width * 3 + 1));
		for (int y = 0; y < height; ++y) {
			raw.write(0); // filter: none
			for (int x = 0; x < width; ++x) {
				int c = rgb[y * width + x];
				raw.write((c >> 16) & 0xFF);
				raw.write((c >> 8) & 0xFF);
				raw.write(c & 0xFF);
			}
		}
		ByteArrayOutputStream zipped = new ByteArrayOutputStream();
		OutputStream df = EaglerZLIB.newDeflaterOutputStream(zipped);
		df.write(raw.toByteArray());
		df.close();

		ByteArrayOutputStream png = new ByteArrayOutputStream();
		png.write(new byte[] { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A });
		ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(ihdr);
		d.writeInt(width);
		d.writeInt(height);
		d.writeByte(8); // bit depth
		d.writeByte(2); // truecolour
		d.writeByte(0);
		d.writeByte(0);
		d.writeByte(0);
		writeChunk(png, "IHDR", ihdr.toByteArray());
		writeChunk(png, "IDAT", zipped.toByteArray());
		writeChunk(png, "IEND", new byte[0]);
		return png.toByteArray();
	}

	private static void writeChunk(OutputStream out, String type, byte[] data) throws IOException {
		DataOutputStream d = new DataOutputStream(out);
		d.writeInt(data.length);
		byte[] t = new byte[] { (byte) type.charAt(0), (byte) type.charAt(1), (byte) type.charAt(2),
				(byte) type.charAt(3) };
		d.write(t);
		d.write(data);
		CRC32 crc = new CRC32();
		crc.update(t, 0, 4);
		crc.update(data, 0, data.length);
		d.writeInt((int) crc.getValue());
	}

	/**
	 * Captures the current frame and writes it to the given file. Returns true if
	 * the icon was written.
	 */
	public static boolean writeWorldIcon(VFile2 file, int width, int height) {
		try {
			int[] pixels = captureIconPixels(width, height);
			if (pixels == null || isBlank(pixels)) {
				return false;
			}
			file.setAllBytes(encodePNG(pixels, ICON_SIZE, ICON_SIZE));
			return true;
		} catch (Throwable t) {
			logger.error("Couldn't save world icon");
			logger.error(t);
			return false;
		}
	}

}
