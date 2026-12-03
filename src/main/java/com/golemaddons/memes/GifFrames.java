package com.golemaddons.memes;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import org.w3c.dom.Node;

/**
 * An animated GIF decoded into whole frames (each composited the way a browser shows it: frame offsets and disposal
 * honoured) and their delays. Refuses anything bigger than the overlay needs. No game types, so it's tested on its own.
 */
public record GifFrames(int width, int height, List<int[]> frames, int[] delaysMs) {
	public static final int MAX_SIDE = 512;
	public static final int MAX_FRAMES = 300;
	/** Browsers treat a delay this short (or none) as 100 ms; so do we. */
	private static final int MIN_DELAY_MS = 20;

	public int totalMs() {
		int t = 0;
		for (int d : delaysMs) t += d;
		return t;
	}

	/** The frame showing {@code ms} into the animation, looping. */
	public int frameAt(long ms) {
		int total = totalMs();
		if (total <= 0 || frames.size() == 1) return 0;
		long t = Math.floorMod(ms, total);
		for (int i = 0; i < delaysMs.length; i++) {
			t -= delaysMs[i];
			if (t < 0) return i;
		}
		return delaysMs.length - 1;
	}

	public static GifFrames read(InputStream in) throws IOException {
		Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
		if (!readers.hasNext()) throw new IOException("no GIF reader");
		ImageReader r = readers.next();
		try (ImageInputStream iis = ImageIO.createImageInputStream(in)) {
			r.setInput(iis, false, false);
			int count = Math.min(r.getNumImages(true), MAX_FRAMES);
			if (count <= 0) throw new IOException("no frames");
			int w = 0, h = 0;
			Node screen = child(r.getStreamMetadata() == null ? null : root(r.getStreamMetadata(), "javax_imageio_gif_stream_1.0"), "LogicalScreenDescriptor");
			if (screen != null) {
				w = attr(screen, "logicalScreenWidth", 0);
				h = attr(screen, "logicalScreenHeight", 0);
			}
			if (w <= 0 || h <= 0) {
				w = r.getWidth(0);
				h = r.getHeight(0);
			}
			if (w <= 0 || h <= 0 || w > MAX_SIDE || h > MAX_SIDE) throw new IOException("GIF is " + w + "x" + h);
			BufferedImage canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
			List<int[]> frames = new ArrayList<>(count);
			int[] delays = new int[count];
			for (int i = 0; i < count; i++) {
				BufferedImage img = r.read(i);
				Node meta = root(r.getImageMetadata(i), "javax_imageio_gif_image_1.0");
				Node desc = child(meta, "ImageDescriptor");
				Node gce = child(meta, "GraphicControlExtension");
				int x = attr(desc, "imageLeftPosition", 0), y = attr(desc, "imageTopPosition", 0);
				String disposal = gce == null ? "none" : gce.getAttributes().getNamedItem("disposalMethod").getNodeValue();
				int delay = gce == null ? 0 : attr(gce, "delayTime", 0) * 10;
				delays[i] = delay < MIN_DELAY_MS ? 100 : delay;
				int[] before = disposal.equals("restoreToPrevious") ? canvas.getRGB(0, 0, w, h, null, 0, w) : null;
				Graphics2D g = canvas.createGraphics();
				g.drawImage(img, x, y, null);
				g.dispose();
				frames.add(canvas.getRGB(0, 0, w, h, null, 0, w));
				if (disposal.equals("restoreToBackgroundColor")) {
					Graphics2D c = canvas.createGraphics();
					c.setComposite(AlphaComposite.Clear);
					c.fillRect(x, y, img.getWidth(), img.getHeight());
					c.dispose();
				} else if (before != null) {
					canvas.setRGB(0, 0, w, h, before, 0, w);
				}
			}
			return new GifFrames(w, h, List.copyOf(frames), delays);
		} finally {
			r.dispose();
		}
	}

	private static Node root(IIOMetadata m, String format) {
		try {
			return m == null ? null : m.getAsTree(format);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static Node child(Node parent, String name) {
		if (parent == null) return null;
		for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) if (n.getNodeName().equals(name)) return n;
		return null;
	}

	private static int attr(Node n, String name, int fallback) {
		if (n == null || n.getAttributes() == null) return fallback;
		Node a = n.getAttributes().getNamedItem(name);
		try {
			return a == null ? fallback : Integer.parseInt(a.getNodeValue());
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}
