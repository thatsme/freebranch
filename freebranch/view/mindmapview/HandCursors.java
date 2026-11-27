/*FreeBranch - mind mapping software based on FreeMind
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
package freebranch.view.mindmapview;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Toolkit;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * Open and closed hand cursors for moving nodes by their handle. Java's
 * MOVE_CURSOR is a plain arrow on macOS, and the system hand cursors are
 * not available to Java, so they are drawn here (on a 32 unit grid).
 */
final class HandCursors {

	private static Cursor sOpen;
	private static Cursor sClosed;

	private HandCursors() {
	}

	/** The hand over a node's handle: the node can be moved. */
	static synchronized Cursor open() {
		if (sOpen == null) {
			sOpen = create(false, "FreeBranch open hand");
		}
		return sOpen;
	}

	/** The hand while a node is moved. */
	static synchronized Cursor closed() {
		if (sClosed == null) {
			sClosed = create(true, "FreeBranch closed hand");
		}
		return sClosed;
	}

	private static Cursor create(boolean pClosed, String pName) {
		try {
			if (GraphicsEnvironment.isHeadless()) {
				return Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR);
			}
			Toolkit toolkit = Toolkit.getDefaultToolkit();
			Dimension size = toolkit.getBestCursorSize(32, 32);
			if (size.width <= 0 || size.height <= 0) {
				// custom cursors not supported
				return Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR);
			}
			BufferedImage image = image(pClosed, size.width, size.height);
			return toolkit.createCustomCursor(image, new Point(size.width / 2,
					size.height / 2), pName);
		} catch (RuntimeException e) {
			return Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR);
		}
	}

	private static BufferedImage image(boolean pClosed, int pWidth, int pHeight) {
		BufferedImage img = new BufferedImage(pWidth, pHeight,
				BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
				RenderingHints.VALUE_STROKE_PURE);
		g.scale(pWidth / 32.0, pHeight / 32.0);
		Area hand = hand(pClosed);
		g.setColor(Color.WHITE);
		g.fill(hand);
		g.setColor(Color.BLACK);
		g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND,
				BasicStroke.JOIN_ROUND));
		g.draw(hand);
		if (!pClosed) {
			// the gaps between the fingers, down to the palm
			for (double x : new double[] { 12.3, 15.8, 19.3 }) {
				g.draw(new Line2D.Double(x, 13, x, 16));
			}
		}
		g.dispose();
		return img;
	}

	private static Area hand(boolean pClosed) {
		Area hand = new Area(new RoundRectangle2D.Double(8.5, 13.5, 15, 13, 8,
				8));
		double w = 3.4;
		double[] xs = { 8.8, 12.3, 15.8, 19.3 };
		double[] tops = pClosed ? new double[] { 11.5, 10.5, 10.5, 11.5 }
				: new double[] { 6.5, 4.5, 5, 7.5 };
		for (int i = 0; i < xs.length; i++) {
			hand.add(new Area(finger(xs[i], tops[i], 17, w)));
		}
		AffineTransform t = new AffineTransform();
		if (pClosed) {
			t.translate(7.2, 15.5);
			t.rotate(Math.toRadians(-60));
		} else {
			t.translate(5.2, 13.2);
			t.rotate(Math.toRadians(-40));
		}
		hand.add(new Area(t.createTransformedShape(finger(0, 0, pClosed ? 6
				: 9, w))));
		return hand;
	}

	private static Shape finger(double pX, double pTop, double pBottom,
			double pWidth) {
		return new RoundRectangle2D.Double(pX, pTop, pWidth, pBottom - pTop,
				pWidth, pWidth);
	}
}
