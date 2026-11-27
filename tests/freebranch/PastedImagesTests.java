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

package tests.freebranch;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

import junit.framework.TestCase;
import freebranch.modes.mindmapmode.actions.PastedImages;

/** Storing pasted images and building the node text that shows them. */
public class PastedImagesTests extends TestCase {

	private File mDir;
	private File mMap;

	protected void setUp() throws Exception {
		mDir = new File("bin/test-pasted-images");
		deleteTree(mDir);
		assertTrue(mDir.mkdirs());
		mMap = new File(mDir, "My Map.mm");
	}

	protected void tearDown() throws Exception {
		deleteTree(mDir);
	}

	public void testImageFolderIsNamedAfterMap() {
		assertEquals(new File(mDir, "My Map_files"),
				PastedImages.imageFolder(mMap));
	}

	public void testStoresTransparentImageAsPng() throws Exception {
		BufferedImage image = new BufferedImage(40, 30,
				BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setColor(new Color(255, 0, 0, 128));
		g.fillRect(0, 0, 20, 30);
		g.dispose();

		File stored = PastedImages.store(image, mMap);
		assertEquals(PastedImages.imageFolder(mMap), stored.getParentFile());
		assertTrue(stored.getName().matches(
				"image-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.png"));
		BufferedImage read = ImageIO.read(stored);
		assertEquals(40, read.getWidth());
		assertEquals(30, read.getHeight());
		// transparency survives (JPEG could not store it)
		assertTrue(read.getColorModel().hasAlpha());

		File second = PastedImages.store(image, mMap);
		assertFalse("same second must not overwrite", second.equals(stored));
	}

	public void testSizeIsReadFromFile() throws Exception {
		File stored = PastedImages.store(new BufferedImage(1200, 600,
				BufferedImage.TYPE_INT_RGB), mMap);
		assertEquals(new Dimension(1200, 600), PastedImages.sizeOf(stored));
	}

	public void testLargeImagesAreShownScaledDown() {
		String html = PastedImages.nodeHtml("a.png", new Dimension(1200, 600));
		assertTrue(html, html.indexOf("width=\""
				+ PastedImages.MAX_DISPLAY_WIDTH + "\"") >= 0);
		assertTrue(html, html.indexOf("height=\"240\"") >= 0);
	}

	public void testSmallImagesKeepTheirSize() {
		String html = PastedImages.nodeHtml("a.png", new Dimension(100, 50));
		assertEquals("<html><body><img src=\"a.png\"/></body></html>", html);
	}

	public void testNodeTextUsesPathRelativeToMap() throws Exception {
		File stored = PastedImages.store(new BufferedImage(10, 10,
				BufferedImage.TYPE_INT_RGB), mMap);
		String html = PastedImages.nodeHtml(stored, mMap);
		assertTrue(html, html.indexOf("src=\"My%20Map_files/") >= 0
				|| html.indexOf("src=\"My Map_files/") >= 0);
	}

	public void testRecognizesImageFiles() {
		assertTrue(PastedImages.isImageFile(new File("x.PNG")));
		assertTrue(PastedImages.isImageFile(new File("x.jpeg")));
		assertFalse(PastedImages.isImageFile(new File("x.pdf")));
	}

	private static void deleteTree(File file) {
		File[] children = file.listFiles();
		if (children != null) {
			for (int i = 0; i < children.length; i++) {
				deleteTree(children[i]);
			}
		}
		file.delete();
	}
}
