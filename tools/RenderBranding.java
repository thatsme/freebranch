// Renders the application icon and splash image from the SVG sources in
// images/branding/. Run from the repository root:
//
//   java -cp lib/jsvg-2.2.0.jar tools/RenderBranding.java
//
// Writes images/FreeBranchIcon-<size>.png, images/FreeBranch.ico,
// images/FreeBranch.icns, images/FreeBranchSplash.png and
// plugins/help/doc/freebranch-logo.png.

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.parser.SVGLoader;
import com.github.weisj.jsvg.view.ViewBox;

import javax.imageio.ImageIO;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class RenderBranding {

	static final int[] PNG_SIZES = { 16, 24, 32, 48, 64, 128, 256 };
	static final int[] ICO_SIZES = { 16, 24, 32, 48, 64, 128, 256 };

	public static void main(String[] args) throws Exception {
		File out = new File("images");
		SVGDocument icon = load("images/branding/freebranch-icon.svg");
		Map<Integer, byte[]> pngs = new LinkedHashMap<>();
		for (int size : new int[] { 16, 24, 32, 48, 64, 128, 256, 512, 1024 }) {
			pngs.put(size, png(render(icon, size, size)));
		}
		for (int size : PNG_SIZES) {
			write(new File(out, "FreeBranchIcon-" + size + ".png"), pngs.get(size));
		}
		write(new File(out, "FreeBranch.ico"), ico(pngs));
		write(new File(out, "FreeBranch.icns"), icns(pngs));

		SVGDocument splash = load("images/branding/freebranch-splash.svg");
		write(new File(out, "FreeBranchSplash.png"), png(render(splash, 300, 200)));

		SVGDocument logo = load("images/branding/freebranch-logo.svg");
		write(new File("plugins/help/doc/freebranch-logo.png"), png(render(logo, 132, 70)));
		System.out.println("Branding images written to " + out.getAbsolutePath());
	}

	static SVGDocument load(String path) throws IOException {
		SVGDocument doc = new SVGLoader().load(new File(path).toURI().toURL());
		if (doc == null) {
			throw new IOException("Cannot parse " + path);
		}
		return doc;
	}

	static BufferedImage render(SVGDocument doc, int w, int h) {
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		doc.render((Component) null, g, new ViewBox(0, 0, w, h));
		g.dispose();
		return img;
	}

	static byte[] png(BufferedImage img) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		ImageIO.write(img, "png", bytes);
		return bytes.toByteArray();
	}

	/** Windows icon with PNG-compressed entries (supported since Vista). */
	static byte[] ico(Map<Integer, byte[]> pngs) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		int count = ICO_SIZES.length;
		le16(bytes, 0);
		le16(bytes, 1);
		le16(bytes, count);
		int offset = 6 + 16 * count;
		for (int size : ICO_SIZES) {
			byte[] data = pngs.get(size);
			bytes.write(size >= 256 ? 0 : size);
			bytes.write(size >= 256 ? 0 : size);
			bytes.write(0);
			bytes.write(0);
			le16(bytes, 1);
			le16(bytes, 32);
			le32(bytes, data.length);
			le32(bytes, offset);
			offset += data.length;
		}
		for (int size : ICO_SIZES) {
			bytes.write(pngs.get(size));
		}
		return bytes.toByteArray();
	}

	/** macOS icon with PNG entries. */
	static byte[] icns(Map<Integer, byte[]> pngs) throws IOException {
		String[][] types = { { "icp4", "16" }, { "icp5", "32" }, { "icp6", "64" },
				{ "ic07", "128" }, { "ic08", "256" }, { "ic09", "512" }, { "ic10", "1024" } };
		ByteArrayOutputStream body = new ByteArrayOutputStream();
		DataOutputStream d = new DataOutputStream(body);
		for (String[] t : types) {
			byte[] data = pngs.get(Integer.parseInt(t[1]));
			d.writeBytes(t[0]);
			d.writeInt(8 + data.length);
			d.write(data);
		}
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		DataOutputStream h = new DataOutputStream(bytes);
		h.writeBytes("icns");
		h.writeInt(8 + body.size());
		h.write(body.toByteArray());
		return bytes.toByteArray();
	}

	static void le16(ByteArrayOutputStream b, int v) {
		b.write(v & 0xff);
		b.write((v >> 8) & 0xff);
	}

	static void le32(ByteArrayOutputStream b, int v) {
		le16(b, v & 0xffff);
		le16(b, (v >> 16) & 0xffff);
	}

	static void write(File f, byte[] data) throws IOException {
		try (FileOutputStream o = new FileOutputStream(f)) {
			o.write(data);
		}
	}
}
