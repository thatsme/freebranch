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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import freebranch.modes.MindMapNode;

/**
 * A node's properties as shown in documents (HTML, Writer, Word...): name
 * and value formatted for people (local dates, grouped numbers, ✓ for yes),
 * followed by the totals of number properties the node has no value for.
 * Data exports (Markdown, CSV, spreadsheets) use the stored values instead.
 */
public final class PropertyRows {

	/** One property: its name, the text to show, its type. */
	public static final class Row {
		public final String name;
		public final String value;
		/** The stored value (ISO date, plain number...). */
		public final String stored;
		public final PropertyType type;
		/** A total of the nodes below (not stored on the node). */
		public final boolean total;

		Row(String name, String value, String stored, PropertyType type,
				boolean total) {
			this.name = name;
			this.value = value;
			this.stored = stored;
			this.type = type;
			this.total = total;
		}
	}

	private PropertyRows() {
	}

	/** The node's properties (non-empty), then its totals. */
	public static List<Row> of(MindMapNode node, Locale locale) {
		List<Row> rows = new ArrayList<>();
		NodeAttributeTableModel attributes = node.getAttributes();
		AttributeRegistry registry = node.getMap() != null ? node.getMap()
				.getRegistry().getAttributes() : null;
		if (attributes != null) {
			for (int i = 0; i < attributes.getRowCount(); i++) {
				String name = String.valueOf(attributes.getName(i));
				if (MapSettings.isSetting(name)) {
					continue; // settings of the map, not content
				}
				Object v = attributes.getValue(i);
				String value = v == null ? "" : v.toString().trim();
				if (value.isEmpty()) {
					continue;
				}
				PropertyType type = typeOf(registry, name);
				rows.add(new Row(name, show(type, value, locale), value, type,
						false));
			}
		}
		if (registry != null) {
			for (int i = 0; i < registry.size(); i++) {
				String name = registry.getKey(i).toString();
				if (MapSettings.isSetting(name) || !PropertyTotals.sums(registry.getElement(i))
						|| PropertyTotals.own(node, name) != null) {
					continue;
				}
				BigDecimal total = PropertyTotals.total(node, name);
				if (total != null) {
					String plain = PropertyTotals.plain(total);
					rows.add(new Row(name, "Σ " + PropertyType.NUMBER.display(
							plain, locale), plain, PropertyType.NUMBER, true));
				}
			}
		}
		return rows;
	}

	private static PropertyType typeOf(AttributeRegistry registry, String name) {
		AttributeRegistryElement element = registry != null ? registry
				.getElement(name) : null;
		return element != null ? element.getType() : PropertyType.TEXT;
	}

	private static String show(PropertyType type, String value, Locale locale) {
		if (type == PropertyType.CHECKBOX) {
			Boolean b = PropertyType.bool(value);
			if (b != null) {
				return b.booleanValue() ? "✓" : "✗";
			}
		}
		return type.display(value, locale);
	}
}
