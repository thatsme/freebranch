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

package freebranch.main;

import java.awt.Color;

import javax.swing.UIManager;

/**
 * Default appearance of maps: either the classic FreeBranch rendering or the
 * modern one (branch colors, tapered edges, filled root, theme-aware
 * colors). Only defaults are affected; colors and styles stored in a map
 * always win, and nothing here is written to map files.
 */
public final class MapStyle {

	/** Property selecting the rendering: "modern" (default) or "classic". */
	public static final String PROPERTY = "map_style";

	private static final Color[] LIGHT_BRANCHES = { new Color(0x2563EB),
			new Color(0xDC2626), new Color(0x16A34A), new Color(0xD97706),
			new Color(0x7C3AED), new Color(0x0891B2), new Color(0xDB2777),
			new Color(0x65A30D) };

	private static final Color[] DARK_BRANCHES = { new Color(0x60A5FA),
			new Color(0xF87171), new Color(0x4ADE80), new Color(0xFBBF24),
			new Color(0xA78BFA), new Color(0x22D3EE), new Color(0xF472B6),
			new Color(0xA3E635) };

	private MapStyle() {
	}

	public static boolean isModern() {
		Resources resources = Resources.getInstance();
		return resources == null
				|| !"classic".equals(resources.getProperty(PROPERTY));
	}

	/** True if the current look and feel has a dark background. */
	public static boolean isDark() {
		Object flag = UIManager.get("laf.dark");
		if (flag instanceof Boolean) {
			return ((Boolean) flag).booleanValue();
		}
		Color panel = UIManager.getColor("Panel.background");
		return panel != null && luminance(panel) < 0.5d;
	}

	/** Edge color of the main branch with the given index below the root. */
	public static Color branchColor(int index) {
		Color[] palette = isDark() ? DARK_BRANCHES : LIGHT_BRANCHES;
		return palette[Math.abs(index) % palette.length];
	}

	public static Color darkBackground() {
		return new Color(0x1E1F22);
	}

	public static Color darkText() {
		return new Color(0xDFE1E5);
	}

	public static Color darkSelection() {
		return new Color(0x2E436E);
	}

	public static Color rootFill() {
		return isDark() ? new Color(0xE5E7EB) : new Color(0x1F2937);
	}

	public static Color rootText() {
		return isDark() ? new Color(0x111827) : Color.WHITE;
	}

	/** Stroke width (unzoomed) of a default edge ending at the given level. */
	public static float edgeWidth(int targetLevel) {
		if (targetLevel <= 1) {
			return 3.2f;
		}
		if (targetLevel == 2) {
			return 2.0f;
		}
		return 1.4f;
	}

	/** Mixes color into background; share is the weight of color (0..1). */
	public static Color tint(Color color, Color background, float share) {
		float rest = 1f - share;
		return new Color(
				Math.round(color.getRed() * share + background.getRed() * rest),
				Math.round(color.getGreen() * share + background.getGreen()
						* rest), Math.round(color.getBlue() * share
						+ background.getBlue() * rest));
	}

	/**
	 * Returns text, lightened or darkened just enough to reach a readable
	 * contrast ratio (WCAG) against background. Used for colors stored in
	 * maps made for another background (e.g. dark blue text on a dark
	 * canvas).
	 */
	public static Color ensureContrast(Color text, Color background) {
		final double minimum = 4.0d;
		if (text == null || background == null
				|| contrast(text, background) >= minimum) {
			return text;
		}
		Color target = relativeLuminance(background) < 0.4d ? Color.WHITE
				: Color.BLACK;
		Color result = text;
		for (float share = 0.1f; share <= 1.0f; share += 0.1f) {
			result = tint(target, text, share);
			if (contrast(result, background) >= minimum) {
				break;
			}
		}
		return result;
	}

	/**
	 * True for a dark color, e.g. the background of a map with a dark theme
	 * (Blueprint) while the look and feel is light.
	 */
	public static boolean isDark(Color c) {
		return c != null && luminance(c) < 0.5d;
	}

	private static double contrast(Color a, Color b) {
		double la = relativeLuminance(a) + 0.05d;
		double lb = relativeLuminance(b) + 0.05d;
		return la > lb ? la / lb : lb / la;
	}

	private static double relativeLuminance(Color c) {
		return 0.2126d * linear(c.getRed()) + 0.7152d * linear(c.getGreen())
				+ 0.0722d * linear(c.getBlue());
	}

	private static double linear(int channel) {
		double v = channel / 255d;
		return v <= 0.03928d ? v / 12.92d : Math.pow((v + 0.055d) / 1.055d,
				2.4d);
	}

	private static double luminance(Color c) {
		return (0.299d * c.getRed() + 0.587d * c.getGreen() + 0.114d * c
				.getBlue()) / 255d;
	}
}
