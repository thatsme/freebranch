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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;

/**
 * Edge style "horizontal" (Freeplane's name): out of the parent
 * horizontally, vertically half way, then horizontally into the child, with
 * rounded corners.
 */
public class ElbowEdgeView extends EdgeView {

	/** corner radius at 100% zoom */
	private static final int RADIUS = 6;

	private final Path2D.Float path = new Path2D.Float();

	private void update() {
		float midX = (start.x + end.x) / 2f;
		float dx = Math.abs(midX - start.x);
		float dy = Math.abs(end.y - start.y);
		float r = Math.min(getMap().getZoomed(RADIUS), Math.min(dx, dy / 2));
		path.reset();
		path.moveTo(start.x, start.y);
		if (r < 0.5f) {
			// level or too close for corners: straight
			path.lineTo(midX, start.y);
			path.lineTo(midX, end.y);
			path.lineTo(end.x, end.y);
			return;
		}
		float sx = Math.signum(end.x - start.x);
		float sy = Math.signum(end.y - start.y);
		path.lineTo(midX - sx * r, start.y);
		path.quadTo(midX, start.y, midX, start.y + sy * r);
		path.lineTo(midX, end.y - sy * r);
		path.quadTo(midX, end.y, midX + sx * r, end.y);
		path.lineTo(end.x, end.y);
	}

	protected void paint(Graphics2D g) {
		update();
		final Color color = getColor();
		g.setColor(color);
		final Stroke stroke = getStroke();
		g.setStroke(stroke);
		g.draw(path);
		if (isTargetEclipsed()) {
			g.setColor(g.getBackground());
			g.setStroke(getEclipsedStroke());
			g.draw(path);
			g.setStroke(stroke);
			g.setColor(color);
		}
	}

	public Color getColor() {
		return getModel().getColor();
	}
}
