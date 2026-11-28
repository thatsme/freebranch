/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2026  Joerg Mueller, Daniel Polansky, Christian Foltin and others.
 *
 *See COPYING for Details
 *
 *This program is free software; you can redistribute it and/or
 *modify it under the terms of the GNU General Public License
 *as published by the Free Software Foundation; either version 2
 *of the License, or (at your option) any later version.
 *
 *This program is distributed in the hope that it will be useful,
 *but WITHOUT ANY WARRANTY; without even the implied warranty of
 *MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *GNU General Public License for more details.
 *
 *You should have received a copy of the GNU General Public License
 *along with this program; if not, write to the Free Software
 *Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 */

package freebranch.modes.mindmapmode.actions;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import freebranch.main.FreeBranchCommon;
import freebranch.main.Tools;

/**
 * Images pasted or dropped into a map. Clipboard images are stored as PNG in
 * a folder next to the map ("&lt;map name&gt;_files"); nodes show images
 * wider than {@link #MAX_DISPLAY_WIDTH} scaled down (the file keeps its full
 * size).
 */
public final class PastedImages {

	/** Widest image shown at full size in a node, in pixels. */
	public static final int MAX_DISPLAY_WIDTH = 480;

	private PastedImages() {
	}

	/** True for files FreeBranch shows as images (by extension). */
	public static boolean isImageFile(File file) {
		String name = file.getName().toLowerCase(Locale.ROOT);
		return name.endsWith(".png") || name.endsWith(".jpg")
				|| name.endsWith(".jpeg") || name.endsWith(".gif");
	}

	/** The folder for images of the given map: "&lt;map&gt;_files". */
	public static File imageFolder(File mapFile) {
		String name = mapFile.getName();
		if (name.endsWith(FreeBranchCommon.FREEBRANCH_FILE_EXTENSION)) {
			name = name.substring(0, name.length()
					- FreeBranchCommon.FREEBRANCH_FILE_EXTENSION.length());
		}
		return new File(mapFile.getParentFile(), name + "_files");
	}

	/**
	 * Saves the image as PNG in the map's image folder.
	 *
	 * @return the file written.
	 */
	public static File store(Image image, File mapFile) throws IOException {
		File folder = imageFolder(mapFile);
		if (!folder.isDirectory() && !folder.mkdirs()) {
			throw new IOException("Cannot create " + folder);
		}
		String stamp = new SimpleDateFormat("yyyy-MM-dd-HHmmss")
				.format(new Date());
		File target = new File(folder, "image-" + stamp + ".png");
		for (int i = 2; target.exists(); i++) {
			target = new File(folder, "image-" + stamp + "-" + i + ".png");
		}
		if (!ImageIO.write(toBuffered(image), "png", target)) {
			throw new IOException("No PNG writer for " + image);
		}
		return target;
	}

	/** Node text showing the image (link relative to the map if possible). */
	public static String nodeHtml(File imageFile, File mapFile) {
		String src = mapFile != null ? Tools.fileToRelativeUrlString(
				imageFile, mapFile) : imageFile.toURI().toString();
		return nodeHtml(src, sizeOf(imageFile));
	}

	/** Node text showing the image at src, scaled down if wider than the max. */
	public static String nodeHtml(String src, Dimension size) {
		StringBuilder html = new StringBuilder("<html><body><img src=\"");
		html.append(src.replace("\"", "%22")).append('"');
		if (size != null && size.width > MAX_DISPLAY_WIDTH) {
			int height = Math.max(1, size.height * MAX_DISPLAY_WIDTH
					/ size.width);
			html.append(" width=\"").append(MAX_DISPLAY_WIDTH)
					.append("\" height=\"").append(height).append('"');
		}
		return html.append("/></body></html>").toString();
	}

	/** Image size read from the file header, or null. */
	public static Dimension sizeOf(File imageFile) {
		try (ImageInputStream in = ImageIO.createImageInputStream(imageFile)) {
			if (in == null) {
				return null;
			}
			Iterator readers = ImageIO.getImageReaders(in);
			if (!readers.hasNext()) {
				return null;
			}
			ImageReader reader = (ImageReader) readers.next();
			try {
				reader.setInput(in);
				return new Dimension(reader.getWidth(0), reader.getHeight(0));
			} finally {
				reader.dispose();
			}
		} catch (IOException e) {
			return null;
		}
	}

	private static BufferedImage toBuffered(Image image) {
		if (image instanceof BufferedImage) {
			return (BufferedImage) image;
		}
		BufferedImage copy = new BufferedImage(image.getWidth(null),
				image.getHeight(null), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = copy.createGraphics();
		g.drawImage(image, 0, 0, null);
		g.dispose();
		return copy;
	}
}
