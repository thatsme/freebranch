/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2007  Joerg Mueller, Daniel Polansky, Christian Foltin, Dimitri Polivaev and others.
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

package freebranch.view.mindmapview;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.util.Iterator;

import freebranch.main.MapTheme;
import freebranch.main.Tools;
import freebranch.modes.EdgeAdapter;
import freebranch.modes.MindMapEdge;
import freebranch.modes.MindMapNode;

class ForkMainView extends MainView {
	public void paint(Graphics graphics) {
		Graphics2D g = (Graphics2D) graphics;

		final NodeView nodeView = getNodeView();
		final MindMapNode model = nodeView.getModel();
		if (model == null)
			return;

		Object renderingHint = getController().setEdgesRenderingHint(g);
		paintSelected(g);
		paintDragOver(g);

		int edgeWidth = getEdgeWidth();
		Color oldColor = g.getColor();
		int y = getLineY();
		int x0 = 0;
		int x1 = getWidth();
		float w = getTaperedWidth();
		if (w > 0) {
			// Underline continues the tapered edge in the branch color.
			g.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND,
					BasicStroke.JOIN_ROUND));
			// keep the whole stroke, including round caps, inside the view
			int half = (int) Math.ceil(w / 2);
			x0 = half;
			x1 = getWidth() - half - 1;
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
					RenderingHints.VALUE_ANTIALIAS_ON);
		} else {
			g.setStroke(new BasicStroke(edgeWidth));
		}
		// Draw a standard node
		g.setColor(model.getEdge().getColor());
		g.drawLine(x0, y, x1, y);
		g.setColor(oldColor);
		Tools.restoreAntialiasing(g, renderingHint);
		super.paint(g);
	}

	protected int getMainViewWidthWithFoldingMark() {
		int width = getWidth();
		if (getNodeView().getModel().isFolded()) {
			width += getZoomedFoldingSymbolHalfWidth() * 2
					+ getZoomedFoldingSymbolHalfWidth();
		}
		return width;
	}

	protected int getMainViewHeightWithFoldingMark() {
		int height = getHeight();
		if (getNodeView().getModel().isFolded()) {
			height += getZoomedFoldingSymbolHalfWidth();
		}
		return height;
	}

	public int getDeltaX() {
		if (getNodeView().getModel().isFolded() && getNodeView().isLeft()) {
			return super.getDeltaX() + getZoomedFoldingSymbolHalfWidth() * 3;
		}
		return super.getDeltaX();
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see freebranch.view.mindmapview.NodeView#getStyle()
	 */
	String getStyle() {
		return MindMapNode.STYLE_FORK;
	}

	/**
	 * Returns the relative position of the Edge
	 */
	int getAlignment() {
		return NodeView.ALIGN_BOTTOM;
	}

	/**
	 * The width of the underline in the modern map style (tapered edges, the
	 * width of the edge into this node), or 0 in the classic style.
	 */
	private float getTaperedWidth() {
		MindMapNode model = getNodeView().getModel();
		MapTheme theme = MapTheme.of(model);
		if (!theme.isModern()
				|| model.getEdge().getWidth() != EdgeAdapter.WIDTH_THIN) {
			return 0;
		}
		return Math.max(1f, theme.edgeWidth(model.getNodeLevel())
				* getNodeView().getMap().getZoom());
	}

	/**
	 * The y of the underline. Edges start and end on it, so that they join
	 * the underline without a step.
	 */
	private int getLineY() {
		float w = getTaperedWidth();
		if (w > 0) {
			return getHeight() - (int) Math.ceil(w / 2) - 1;
		}
		return getHeight() - getEdgeWidth() / 2 - 1;
	}

	Point getLeftPoint() {
		return new Point(0, getLineY());
	}

	protected int getEdgeWidth() {
		MindMapNode nodeModel = getNodeView().getModel();
		MindMapEdge edge = nodeModel.getEdge();
		int edgeWidth = edge.getWidth();
		if (edgeWidth == 0) {
			edgeWidth = 1;
		}
		switch(edge.getStyleAsInt()) {
		case EdgeAdapter.INT_EDGESTYLE_SHARP_BEZIER:
			// intentionally fall through
		case EdgeAdapter.INT_EDGESTYLE_SHARP_LINEAR:
			// here, we take the maximum of width of children:
			edgeWidth = 1;
			for (Iterator it = nodeModel.childrenUnfolded(); it.hasNext();) {
				MindMapNode child = (MindMapNode) it.next();
				edgeWidth = Math.max(edgeWidth, child.getEdge().getWidth());
			}
		}
		return edgeWidth;
	}

	Point getCenterPoint() {
		Point in = new Point(getWidth() / 2, getHeight() / 2);
		return in;
	}

	Point getRightPoint() {
		return new Point(getWidth() - 1, getLineY());
	}

}