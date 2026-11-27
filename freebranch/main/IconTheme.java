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
import java.awt.Component;
import java.awt.Container;
import java.io.InputStream;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;

import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JMenu;
import javax.swing.JToolBar;
import javax.swing.UIManager;

import com.formdev.flatlaf.extras.FlatSVGIcon;

/**
 * Replaces the bitmap icons of toolbar buttons and menu items by scalable
 * SVG icons (images/svg, mapped in images/svg/icon-map.properties). The SVGs
 * are recolored with the look and feel's text color, so they suit light and
 * dark themes. Icons shown inside maps are not touched.
 * <p>
 * Swing's ImageIcon keeps the URL it was loaded from as its description;
 * that is how an icon is matched to its replacement, without changing the
 * many places that create icons.
 */
public final class IconTheme {

	/** Property: "modern" (default) uses SVG icons, "classic" the bitmaps. */
	public static final String PROPERTY = "icon_theme";

	private static final String MAP_RESOURCE = "images/svg/icon-map.properties";
	private static final int TOOLBAR_SIZE = 18;
	private static final int MENU_SIZE = 16;

	private static Properties sMapping;

	private IconTheme() {
	}

	public static boolean isEnabled() {
		Resources resources = Resources.getInstance();
		return resources == null
				|| !"classic".equals(resources.getProperty(PROPERTY));
	}

	/**
	 * Replaces the icons of all buttons and menu items below root (including
	 * the items of menus).
	 */
	public static void apply(Component root) {
		if (root == null || !isEnabled()) {
			return;
		}
		if (root instanceof AbstractButton) {
			AbstractButton button = (AbstractButton) root;
			boolean inToolbar = button.getParent() instanceof JToolBar;
			Icon replacement = replacementFor(button.getIcon(),
					inToolbar ? TOOLBAR_SIZE : MENU_SIZE);
			if (replacement != null) {
				button.setIcon(replacement);
			}
		}
		if (root instanceof JMenu) {
			Component[] items = ((JMenu) root).getMenuComponents();
			for (int i = 0; i < items.length; i++) {
				apply(items[i]);
			}
		}
		if (root instanceof Container) {
			Component[] children = ((Container) root).getComponents();
			for (int i = 0; i < children.length; i++) {
				apply(children[i]);
			}
		}
	}

	/** @return the SVG icon replacing icon, or null if there is none. */
	public static Icon replacementFor(Icon icon, int size) {
		if (!(icon instanceof ImageIcon)) {
			return null;
		}
		String source = ((ImageIcon) icon).getDescription();
		if (source == null) {
			return null;
		}
		String name = svgNameFor(source.replace('\\', '/'));
		if (name == null) {
			return null;
		}
		FlatSVGIcon svg = new FlatSVGIcon("images/svg/" + name + ".svg",
				size, size, IconTheme.class.getClassLoader());
		svg.setColorFilter(new FlatSVGIcon.ColorFilter(IconTheme::themed));
		return svg;
	}

	private static Color themed(Color color) {
		Color text = UIManager.getColor("Label.foreground");
		if (text == null) {
			return color;
		}
		return new Color(text.getRed(), text.getGreen(), text.getBlue(),
				color.getAlpha());
	}

	private static synchronized String svgNameFor(String source) {
		if (sMapping == null) {
			sMapping = new Properties();
			try (InputStream in = IconTheme.class.getClassLoader()
					.getResourceAsStream(MAP_RESOURCE)) {
				if (in != null) {
					sMapping.load(in);
				}
			} catch (Exception e) {
				Resources.getInstance().logException(e);
			}
		}
		for (Iterator it = sMapping.entrySet().iterator(); it.hasNext();) {
			Map.Entry entry = (Map.Entry) it.next();
			if (source.endsWith("/" + entry.getKey())) {
				return (String) entry.getValue();
			}
		}
		return null;
	}
}
