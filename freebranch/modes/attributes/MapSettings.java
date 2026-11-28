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

package freebranch.modes.attributes;

import java.util.LinkedHashMap;
import java.util.Map;

import freebranch.modes.MindMap;

/**
 * Settings of a map (e.g. its report stylesheet), kept in the map file as
 * properties of the root node whose names start with "map:" (so older
 * FreeBranch versions keep them). They are not content: labels, the
 * Properties tab rows, the property table, the Tasks tab and exports leave
 * them out; the Properties tab shows them in its "Map settings" section.
 */
public final class MapSettings {

	public static final String PREFIX = "map:";

	/** The map's report stylesheet (File > Export > "Report: name"). */
	public static final String REPORT = "report";

	private MapSettings() {
	}

	/** True for a property name that is a map setting. */
	public static boolean isSetting(Object name) {
		return name != null && name.toString().startsWith(PREFIX);
	}

	private static NodeAttributeTableModel rootAttributes(MindMap map) {
		if (map == null || map.getRootNode() == null) {
			return null;
		}
		return map.getRootNode().getAttributes();
	}

	private static int row(NodeAttributeTableModel attributes, String key) {
		for (int i = 0; attributes != null && i < attributes.getRowCount(); i++) {
			if ((PREFIX + key).equals(attributes.getName(i))) {
				return i;
			}
		}
		return -1;
	}

	/** The setting's value, or null when it is not set. */
	public static String get(MindMap map, String key) {
		NodeAttributeTableModel attributes = rootAttributes(map);
		int row = row(attributes, key);
		if (row < 0) {
			return null;
		}
		Object v = attributes.getValue(row);
		String s = v == null ? "" : v.toString().trim();
		return s.isEmpty() ? null : s;
	}

	/** All settings of the map, key (without prefix) to value. */
	public static Map<String, String> all(MindMap map) {
		Map<String, String> result = new LinkedHashMap<>();
		NodeAttributeTableModel attributes = rootAttributes(map);
		for (int i = 0; attributes != null && i < attributes.getRowCount(); i++) {
			String name = String.valueOf(attributes.getName(i));
			if (isSetting(name)) {
				Object v = attributes.getValue(i);
				result.put(name.substring(PREFIX.length()), v == null ? ""
						: v.toString());
			}
		}
		return result;
	}

	/**
	 * Sets (or with null / empty removes) a setting. Goes through the
	 * attribute controller, so it can be undone.
	 */
	public static void set(MindMap map, String key, String value) {
		if (map == null || map.getRootNode() == null) {
			return;
		}
		// a root without properties has only a shared empty table: create
		// its own before adding the first setting
		map.getRootNode().createAttributeTableModel();
		NodeAttributeTableModel attributes = rootAttributes(map);
		int row = row(attributes, key);
		boolean empty = value == null || value.trim().isEmpty();
		if (row >= 0) {
			if (empty) {
				attributes.getAttributeController().performRemoveRow(
						attributes, row);
			} else if (!value.equals(attributes.getValue(row))) {
				attributes.setValueAt(value, row, 1);
			}
		} else if (!empty) {
			attributes.getAttributeController().performInsertRow(attributes,
					attributes.getRowCount(), PREFIX + key, value);
		}
	}
}
