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

import java.io.File;
import java.net.InetSocketAddress;
import java.net.URL;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.text.html.HTMLDocument;

import junit.framework.TestCase;

import com.sun.net.httpserver.HttpServer;

import freebranch.main.HtmlSafety;
import freebranch.main.Tools;

/**
 * Node and note HTML loads nothing from the web or from other computers
 * when it is shown.
 */
public class HtmlSafetyTests extends TestCase {

	private HttpServer mServer;
	private final AtomicInteger mRequests = new AtomicInteger();

	protected void setUp() throws Exception {
		mServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		mServer.createContext("/", exchange -> {
			mRequests.incrementAndGet();
			exchange.sendResponseHeaders(404, -1);
			exchange.close();
		});
		mServer.start();
	}

	protected void tearDown() throws Exception {
		mServer.stop(0);
	}

	private String web(String path) {
		return "http://127.0.0.1:" + mServer.getAddress().getPort() + path;
	}

	private static URL localMap() throws Exception {
		return Tools.fileToUrl(new File(System.getProperty("java.io.tmpdir"),
				"map.mm"));
	}

	public void testRemotePicturesAreEmptied() throws Exception {
		String html = "<html><body><img src=\"" + web("/pixel.png")
				+ "\"><img src='file://server/share/x.png'>"
				+ "<img src=\"pictures/ok.png\"></body></html>";
		String shown = HtmlSafety.forDisplay(html, localMap());
		assertTrue(shown, shown.indexOf("pixel.png") < 0);
		assertTrue(shown, shown.indexOf("server/share") < 0);
		assertTrue(shown, shown.indexOf("pictures/ok.png") >= 0);
	}

	public void testStyleSheetsAndBackgroundsAreRemoved() throws Exception {
		String html = "<html><head><link rel=\"stylesheet\" href=\""
				+ web("/a.css") + "\"><style>@import url(" + web("/b.css")
				+ "); p { background-image: url('" + web("/c.png")
				+ "') }</style></head><body background=\"" + web("/d.png")
				+ "\">x</body></html>";
		String shown = HtmlSafety.forDisplay(html, localMap());
		assertTrue(shown, shown.indexOf("127.0.0.1") < 0);
		assertTrue(shown, shown.indexOf(">x<") >= 0);
	}

	public void testEditorKeepsPictureSources() throws Exception {
		String html = "<html><body><img src=\"" + web("/pixel.png")
				+ "\"></body></html>";
		assertEquals(html, HtmlSafety.forEditor(html, localMap()));
		assertNull(HtmlSafety.imageCache(localMap()).get(new URL(
				web("/pixel.png"))));
	}

	public void testPicturesOnTheMapsOwnServerAreAllowed() throws Exception {
		URL mapOnShare = new URL("file://server/share/maps/map.mm");
		assertTrue(HtmlSafety.mayLoad("pictures/x.png", mapOnShare));
		assertFalse(HtmlSafety.mayLoad("file://other/share/x.png", mapOnShare));
	}

	/** Drawn by Swing as a node and as a note: no request reaches the server. */
	public void testNothingIsFetchedWhenShown() throws Exception {
		String html = "<html><body><img src=\"" + web("/pixel.png")
				+ "\" width=\"10\" height=\"10\"><table background=\""
				+ web("/bg.png") + "\"><tr><td>x</td></tr></table></body></html>";
		JLabel label = new JLabel(HtmlSafety.forDisplay(html, localMap()));
		label.setSize(label.getPreferredSize());
		label.paint(new java.awt.image.BufferedImage(200, 200,
				java.awt.image.BufferedImage.TYPE_INT_ARGB).getGraphics());

		JEditorPane note = new JEditorPane();
		note.setContentType("text/html");
		HTMLDocument doc = (HTMLDocument) note.getDocument();
		doc.putProperty(HtmlSafety.IMAGE_CACHE, HtmlSafety.imageCache(localMap()));
		note.setText(HtmlSafety.forEditor(html, localMap()));
		note.setSize(300, 300);
		note.paint(new java.awt.image.BufferedImage(300, 300,
				java.awt.image.BufferedImage.TYPE_INT_ARGB).getGraphics());
		Thread.sleep(500);
		assertEquals("requests to the web server", 0, mRequests.get());
	}

	/** The same HTML does fetch when shown unfiltered (the test can see it). */
	public void testUnfilteredHtmlFetches() throws Exception {
		JLabel label = new JLabel("<html><body><img src=\"" + web("/pixel.png")
				+ "\" width=\"10\" height=\"10\"></body></html>");
		label.setSize(label.getPreferredSize());
		label.paint(new java.awt.image.BufferedImage(200, 200,
				java.awt.image.BufferedImage.TYPE_INT_ARGB).getGraphics());
		for (int i = 0; i < 20 && mRequests.get() == 0; i++) {
			Thread.sleep(100);
		}
		assertTrue("unfiltered picture fetched", mRequests.get() > 0);
	}
}
