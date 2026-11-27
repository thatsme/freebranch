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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.Iterator;
import java.util.Locale;

/**
 * Type of a node property (attribute). Values are always stored as plain
 * text in maps, so files stay readable by FreeMind 1.0 and other tools:
 * numbers as "1234.5", dates as "2026-12-03", yes/no as "true"/"false".
 * The type belongs to the property name (stored in the attribute registry,
 * or inferred from the values when not set).
 */
public enum PropertyType {
	TEXT("text"), NUMBER("number"), DATE("date"), CHECKBOX("checkbox"),
	CHOICE("choice"), LINK("link");

	private final String id;

	PropertyType(String id) {
		this.id = id;
	}

	/** Name stored in map files (TYPE="..."). */
	public String getId() {
		return id;
	}

	/** @return the type for a stored id, or null if unknown. */
	public static PropertyType fromId(String id) {
		if (id == null) {
			return null;
		}
		for (PropertyType t : values()) {
			if (t.id.equalsIgnoreCase(id.trim())) {
				return t;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------
	// reading stored values

	/** The number in a stored value, or null. Accepts "1,5" as 1.5. */
	public static BigDecimal number(String value) {
		if (value == null) {
			return null;
		}
		String s = value.trim().replace(" ", "");
		if (s.isEmpty()) {
			return null;
		}
		if (s.indexOf(',') >= 0 && s.indexOf('.') < 0) {
			s = s.replace(',', '.');
		}
		try {
			return new BigDecimal(s);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** The date in a stored value (yyyy-mm-dd), or null. */
	public static LocalDate date(String value) {
		if (value == null) {
			return null;
		}
		try {
			return LocalDate.parse(value.trim());
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	/** The yes/no in a stored value, or null if it is neither. */
	public static Boolean bool(String value) {
		if (value == null) {
			return null;
		}
		String s = value.trim().toLowerCase(Locale.ROOT);
		if (s.equals("true") || s.equals("yes") || s.equals("x")
				|| s.equals("1") || s.equals("✓")) {
			return Boolean.TRUE;
		}
		if (s.equals("false") || s.equals("no") || s.equals("0")
				|| s.isEmpty()) {
			return Boolean.FALSE;
		}
		return null;
	}

	private static boolean looksLikeLink(String value) {
		String s = value.trim().toLowerCase(Locale.ROOT);
		return s.startsWith("http://") || s.startsWith("https://")
				|| s.startsWith("mailto:") || s.startsWith("file:");
	}

	/** True if the stored value fits this type (empty always fits). */
	public boolean accepts(String value) {
		if (value == null || value.trim().isEmpty()) {
			return true;
		}
		switch (this) {
		case NUMBER:
			return number(value) != null;
		case DATE:
			return date(value) != null;
		case CHECKBOX:
			return bool(value) != null;
		case LINK:
			return looksLikeLink(value);
		default:
			return true;
		}
	}

	/** Canonical stored form of what the user entered (or the input). */
	public String normalize(String input) {
		if (input == null) {
			return "";
		}
		String s = input.trim();
		switch (this) {
		case NUMBER: {
			BigDecimal n = number(s);
			return n == null ? s : n.stripTrailingZeros().toPlainString();
		}
		case CHECKBOX: {
			Boolean b = bool(s);
			return b == null ? s : b.toString();
		}
		default:
			return s;
		}
	}

	/** Value as shown to people (dates in the local format). */
	public String display(String value, Locale locale) {
		if (value == null) {
			return "";
		}
		switch (this) {
		case NUMBER: {
			BigDecimal n = number(value);
			if (n == null) {
				return value;
			}
			java.text.NumberFormat f = java.text.NumberFormat
					.getNumberInstance(locale);
			f.setMaximumFractionDigits(Math.max(0, n.stripTrailingZeros()
					.scale()));
			return f.format(n);
		}
		case DATE: {
			LocalDate d = date(value);
			return d == null ? value : d.format(DateTimeFormatter
					.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale));
		}
		case CHECKBOX: {
			Boolean b = bool(value);
			return b == null ? value : (b.booleanValue() ? "✓" : "✗");
		}
		default:
			return value;
		}
	}

	/** Orders two stored values of this type (numbers, dates by value). */
	public int compare(String a, String b) {
		switch (this) {
		case NUMBER: {
			BigDecimal x = number(a), y = number(b);
			if (x != null && y != null) {
				return x.compareTo(y);
			}
			break;
		}
		case DATE: {
			LocalDate x = date(a), y = date(b);
			if (x != null && y != null) {
				return x.compareTo(y);
			}
			break;
		}
		default:
		}
		// missing values last, then text order
		if (a == null || a.isEmpty()) {
			return (b == null || b.isEmpty()) ? 0 : 1;
		}
		if (b == null || b.isEmpty()) {
			return -1;
		}
		return a.compareToIgnoreCase(b);
	}

	/**
	 * The type that fits all given values: number, date, yes/no or link if
	 * every non-empty value is one, otherwise text.
	 */
	public static PropertyType infer(Iterator values) {
		boolean any = false, numbers = true, dates = true, bools = true, links = true;
		while (values.hasNext()) {
			Object o = values.next();
			String v = o == null ? "" : o.toString().trim();
			if (v.isEmpty()) {
				continue;
			}
			any = true;
			numbers &= number(v) != null;
			dates &= date(v) != null;
			bools &= bool(v) != null;
			links &= looksLikeLink(v);
		}
		if (!any) {
			return TEXT;
		}
		if (dates) {
			return DATE;
		}
		if (numbers) {
			return NUMBER;
		}
		if (bools) {
			return CHECKBOX;
		}
		if (links) {
			return LINK;
		}
		return TEXT;
	}
}
