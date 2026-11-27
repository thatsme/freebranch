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
import java.util.ListIterator;

import freebranch.modes.MindMapNode;

/**
 * Totals of number properties: a node without a value of its own shows the
 * sum of the values below it. A child that has its own value counts with
 * that value (it is the total of its branch); a child without one counts
 * with its own total. Totals are computed when shown and never stored.
 */
public final class PropertyTotals {

	private PropertyTotals() {
	}

	/** True if the property is a number that is summed on parent nodes. */
	public static boolean sums(AttributeRegistryElement element) {
		return element != null && element.isSumOnParents()
				&& element.getType() == PropertyType.NUMBER;
	}

	/** The node's own non-empty value of the property, or null. */
	public static String own(MindMapNode node, String name) {
		NodeAttributeTableModel attributes = node.getAttributes();
		if (attributes == null) {
			return null;
		}
		for (int i = 0; i < attributes.getRowCount(); i++) {
			if (name.equals(attributes.getName(i))) {
				Object v = attributes.getValue(i);
				String s = v == null ? "" : v.toString().trim();
				return s.isEmpty() ? null : s;
			}
		}
		return null;
	}

	/** Sum of the values below the node, or null if there are none. */
	public static BigDecimal total(MindMapNode node, String name) {
		BigDecimal sum = null;
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			MindMapNode child = (MindMapNode) it.next();
			String value = own(child, name);
			BigDecimal n = value != null ? PropertyType.number(value)
					: total(child, name);
			if (n != null) {
				sum = sum == null ? n : sum.add(n);
			}
		}
		return sum;
	}

	/** Total in the stored number format (e.g. "12000.5"). */
	public static String plain(BigDecimal n) {
		return n.stripTrailingZeros().toPlainString();
	}
}
