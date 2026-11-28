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

package freebranch.view.mindmapview.attributeview;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.JComponent;

import freebranch.main.MapStyle;
import freebranch.modes.MindMapNode;
import freebranch.modes.attributes.AttributeRegistry;
import freebranch.modes.attributes.AttributeRegistryElement;
import freebranch.modes.attributes.AttributeTableLayoutModel;
import freebranch.modes.attributes.PropertyTotals;
import freebranch.modes.attributes.AttributeTableModel;
import freebranch.modes.attributes.PropertyType;
import freebranch.view.mindmapview.MapView;

/**
 * Node properties shown as small labels below the node text (modern map
 * style), e.g. "Budget 12,000", "Due Dec 15, 2026", "✓ Approved", instead of
 * a table. Which properties appear follows View > Attributes. A double click
 * opens the Properties tab of the side bar.
 */
class PropertyChips extends JComponent {

	private static final int MAX_VALUE = 28;
	private final AttributeView mView;

	PropertyChips(AttributeView view) {
		mView = view;
		setOpaque(false);
		addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent e) {
				// select the node, then edit its properties in the side bar
				mView.getMapView().selectAsTheOnlyOneSelected(
						mView.getNodeView());
				mView.getNode().getMap().getModeController().getController()
						.getSideBar()
						.show(freebranch.controller.SideBar.PROPERTIES);
				e.consume();
			}
		});
	}

	private float zoom() {
		return mView.getMapView().getZoom();
	}

	private Font chipFont() {
		Font base = mView.getNodeView().getMainView().getFont();
		return base.deriveFont(Math.max(8f, base.getSize2D() * 0.8f));
	}

	/** One label: a dimmer part (the name) and the main part (the value). */
	private static final class Label {
		final String dim;
		final String main;
		/** A total computed from the nodes below (not stored). */
		final boolean computed;

		Label(String dim, String main) {
			this(dim, main, false);
		}

		Label(String dim, String main, boolean computed) {
			this.dim = dim;
			this.main = main;
			this.computed = computed;
		}
	}

	/** The labels, in table order. */
	private List labels() {
		List result = new ArrayList();
		AttributeTableModel model = mView.getCurrentAttributeTableModel();
		Locale locale = Locale.getDefault();
		for (int row = 0; row < model.getRowCount(); row++) {
			String name = String.valueOf(model.getValueAt(row, 0));
			if (freebranch.modes.attributes.MapSettings.isSetting(name)) {
				continue; // settings of the map, not shown on it
			}
			Object v = model.getValueAt(row, 1);
			String value = v == null ? "" : v.toString();
			AttributeRegistryElement element = mView.getAttributeRegistry()
					.getElement(name);
			PropertyType type = element != null ? element.getType()
					: PropertyType.TEXT;
			if (type == PropertyType.CHECKBOX) {
				Boolean b = PropertyType.bool(value);
				result.add(new Label("", (b != null && b.booleanValue() ? "✓ "
						: "☐ ") + name));
			} else if (type == PropertyType.LINK) {
				result.add(new Label("", "↗ " + name));
			} else if (!value.trim().isEmpty()) {
				String shown = type.display(value, locale);
				if (shown.length() > MAX_VALUE) {
					shown = shown.substring(0, MAX_VALUE - 1) + "…";
				}
				result.add(new Label(name + "  ", shown));
			}
		}
		// totals of number properties the node has no value for
		AttributeRegistry registry = mView.getAttributeRegistry();
		if (registry.getAttributeViewType() != AttributeTableLayoutModel.HIDE_ALL) {
			MindMapNode node = mView.getNode();
			for (int i = 0; i < registry.size(); i++) {
				AttributeRegistryElement element = registry.getElement(i);
				String name = registry.getKey(i).toString();
				if (!PropertyTotals.sums(element)
						|| PropertyTotals.own(node, name) != null) {
					continue;
				}
				BigDecimal total = PropertyTotals.total(node, name);
				if (total != null) {
					result.add(new Label("Σ " + name + "  ",
							PropertyType.NUMBER.display(
									PropertyTotals.plain(total), locale), true));
				}
			}
		}
		return result;
	}

	/** The chip font, or a font with symbols if it cannot show the text. */
	private Font fontFor(Font font, Label label) {
		if (font.canDisplayUpTo(label.dim + label.main) == -1) {
			return font;
		}
		return new Font(Font.DIALOG, font.getStyle(), font.getSize());
	}

	private int width(Font font, Label label, int padX) {
		FontMetrics fm = getFontMetrics(fontFor(font, label));
		return fm.stringWidth(label.dim) + fm.stringWidth(label.main) + 2
				* padX;
	}

	public Dimension getPreferredSize() {
		List labels = labels();
		if (labels.isEmpty()) {
			return new Dimension(0, 0);
		}
		Font font = chipFont();
		FontMetrics fm = getFontMetrics(font);
		float z = zoom();
		int padX = Math.round(6 * z), gap = Math.round(4 * z), top = Math
				.round(3 * z);
		int maxWidth = Math.max(mView.getNodeView().getMainView().getWidth(),
				Math.round(260 * z));
		int x = 0, lines = 1, widest = 0;
		for (int i = 0; i < labels.size(); i++) {
			int w = width(font, (Label) labels.get(i), padX);
			if (x > 0 && x + w > maxWidth) {
				lines++;
				x = 0;
			}
			x += w + gap;
			widest = Math.max(widest, x - gap);
		}
		int lineHeight = fm.getHeight() + Math.round(4 * z);
		return new Dimension(widest + 2, top + lines * (lineHeight + gap));
	}

	protected void paintComponent(Graphics graphics) {
		List labels = labels();
		if (labels.isEmpty()) {
			return;
		}
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
				RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		Font font = chipFont();
		g.setFont(font);
		FontMetrics fm = g.getFontMetrics();
		float z = zoom();
		int padX = Math.round(6 * z), gap = Math.round(4 * z), top = Math
				.round(3 * z);
		int lineHeight = fm.getHeight() + Math.round(4 * z);
		int arc = lineHeight;
		MindMapNode node = mView.getNode();
		Color branch = node.getEdge().getColor();
		Color background = mView.getMapView().getBackground();
		// the map's own background decides, as a theme may draw a dark map
		// (Blueprint) under a light look and feel
		Color fill = MapStyle.tint(branch, background,
				MapStyle.isDark(background) ? 0.25f : 0.12f);
		Color border = MapStyle.tint(branch, background, 0.45f);
		Color text = MapView.standardNodeTextColor != null ? MapView.standardNodeTextColor
				: Color.BLACK;
		text = MapStyle.ensureContrast(text, fill);
		Color dimText = MapStyle.ensureContrast(
				MapStyle.tint(text, fill, 0.6f), fill);
		int maxWidth = getWidth();
		int x = 0, y = top;
		for (int i = 0; i < labels.size(); i++) {
			Label label = (Label) labels.get(i);
			Font labelFont = fontFor(font, label);
			g.setFont(labelFont);
			FontMetrics lfm = g.getFontMetrics();
			int w = width(font, label, padX);
			if (x > 0 && x + w > maxWidth) {
				x = 0;
				y += lineHeight + gap;
			}
			if (!label.computed) {
				g.setColor(fill);
				g.fillRoundRect(x, y, w, lineHeight, arc, arc);
			}
			g.setColor(border);
			// totals: outline only, dashed
			java.awt.Stroke stroke = g.getStroke();
			if (label.computed) {
				g.setStroke(new java.awt.BasicStroke(Math.max(1f, z),
						java.awt.BasicStroke.CAP_BUTT,
						java.awt.BasicStroke.JOIN_ROUND, 10f, new float[] {
								3 * z, 2 * z }, 0f));
			}
			g.drawRoundRect(x, y, w - 1, lineHeight - 1, arc, arc);
			g.setStroke(stroke);
			int baseline = y + (lineHeight - fm.getHeight()) / 2
					+ fm.getAscent();
			g.setColor(dimText);
			g.drawString(label.dim, x + padX, baseline);
			g.setColor(text);
			g.drawString(label.main, x + padX + lfm.stringWidth(label.dim),
					baseline);
			x += w + gap;
		}
		g.dispose();
	}
}
