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

package freebranch.modes.mindmapmode;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;
import java.util.zip.ZipOutputStream;

import freebranch.modes.MindMapNode;
import freebranch.modes.attributes.AttributeRegistry;
import freebranch.modes.attributes.AttributeRegistryElement;
import freebranch.modes.attributes.NodeAttributeTableModel;
import freebranch.modes.attributes.PropertyType;

/**
 * A branch as an Excel workbook (.xlsx, Office Open XML): one row per node
 * with its level and text (indented, rows grouped by level), then one
 * column per property. Numbers, dates and yes/no values are real cells of
 * that kind, so they can be summed, sorted and filtered. The header row is
 * frozen and has filter buttons.
 */
public final class XlsxWriter {

	/** Style ids in styles.xml. */
	private static final int HEADER = 1, DATE = 2, FIRST_INDENT = 3;
	private static final int MAX_INDENT = 8;

	private final List<MindMapNode> mNodes = new ArrayList<>();
	private final List<Integer> mDepths = new ArrayList<>();
	private final Set<String> mNames = new LinkedHashSet<>();
	private AttributeRegistry mRegistry;

	private XlsxWriter() {
	}

	/** Writes the branch below (and including) root as .xlsx. */
	public static void write(MindMapNode root, OutputStream out)
			throws IOException {
		XlsxWriter w = new XlsxWriter();
		w.mRegistry = root.getMap() != null ? root.getMap().getRegistry()
				.getAttributes() : null;
		w.collect(root, 0);
		w.zip(out);
	}

	private void collect(MindMapNode node, int depth) {
		mNodes.add(node);
		mDepths.add(Integer.valueOf(depth));
		NodeAttributeTableModel attributes = node.getAttributes();
		if (attributes != null) {
			for (int i = 0; i < attributes.getRowCount(); i++) {
				String name = String.valueOf(attributes.getName(i));
				if (!freebranch.modes.attributes.MapSettings.isSetting(name)) {
					mNames.add(name);
				}
			}
		}
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			collect((MindMapNode) it.next(), depth + 1);
		}
	}

	private PropertyType typeOf(String name) {
		AttributeRegistryElement element = mRegistry != null ? mRegistry
				.getElement(name) : null;
		return element != null ? element.getType() : PropertyType.TEXT;
	}

	/** Column letters: 0 = A, 25 = Z, 26 = AA. */
	static String column(int index) {
		StringBuilder s = new StringBuilder();
		for (int i = index + 1; i > 0; i = (i - 1) / 26) {
			s.insert(0, (char) ('A' + (i - 1) % 26));
		}
		return s.toString();
	}

	/** Excel's day number of a date (1900 date system). */
	static long serial(LocalDate date) {
		return ChronoUnit.DAYS.between(LocalDate.of(1899, 12, 30), date);
	}

	private String sheet() {
		List<String> names = new ArrayList<>(mNames);
		int columns = 2 + names.size();
		int rows = 1 + mNodes.size();
		StringBuilder s = new StringBuilder(
				"<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
		s.append("<sheetPr><outlinePr summaryBelow=\"0\"/></sheetPr>");
		s.append("<dimension ref=\"A1:").append(column(columns - 1)).append(rows)
				.append("\"/>");
		s.append("<sheetViews><sheetView workbookViewId=\"0\">")
				.append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
				.append("</sheetView></sheetViews>");
		s.append("<sheetFormatPr defaultRowHeight=\"15\"/>");
		s.append("<cols><col min=\"1\" max=\"1\" width=\"7\" customWidth=\"1\"/>")
				.append("<col min=\"2\" max=\"2\" width=\"42\" customWidth=\"1\"/>");
		if (!names.isEmpty()) {
			s.append("<col min=\"3\" max=\"").append(columns)
					.append("\" width=\"16\" customWidth=\"1\"/>");
		}
		s.append("</cols><sheetData>");
		// header
		s.append("<row r=\"1\">");
		text(s, "A1", "Level", HEADER);
		text(s, "B1", "Node", HEADER);
		for (int i = 0; i < names.size(); i++) {
			text(s, column(2 + i) + "1", names.get(i), HEADER);
		}
		s.append("</row>");
		for (int n = 0; n < mNodes.size(); n++) {
			MindMapNode node = mNodes.get(n);
			int depth = mDepths.get(n).intValue();
			int r = n + 2;
			s.append("<row r=\"").append(r).append('"');
			if (depth > 0) {
				s.append(" outlineLevel=\"").append(Math.min(depth, 7))
						.append('"');
			}
			s.append('>');
			s.append("<c r=\"A").append(r).append("\"><v>").append(depth)
					.append("</v></c>");
			text(s, "B" + r, DocxWriter.text(node), FIRST_INDENT
					+ Math.min(depth, MAX_INDENT));
			NodeAttributeTableModel attributes = node.getAttributes();
			for (int i = 0; i < names.size(); i++) {
				String value = valueOf(attributes, names.get(i));
				if (value == null || value.isEmpty()) {
					continue;
				}
				cell(s, column(2 + i) + r, value, typeOf(names.get(i)));
			}
			s.append("</row>");
		}
		s.append("</sheetData>");
		s.append("<autoFilter ref=\"A1:").append(column(columns - 1))
				.append(rows).append("\"/>");
		s.append("</worksheet>");
		return s.toString();
	}

	private static String valueOf(NodeAttributeTableModel attributes,
			String name) {
		if (attributes == null) {
			return null;
		}
		for (int i = 0; i < attributes.getRowCount(); i++) {
			if (name.equals(attributes.getName(i))) {
				Object v = attributes.getValue(i);
				return v == null ? null : v.toString().trim();
			}
		}
		return null;
	}

	/** A cell of the property's kind, or text if the value does not fit. */
	private static void cell(StringBuilder s, String ref, String value,
			PropertyType type) {
		switch (type) {
		case NUMBER: {
			BigDecimal n = PropertyType.number(value);
			if (n != null) {
				s.append("<c r=\"").append(ref).append("\"><v>")
						.append(n.stripTrailingZeros().toPlainString())
						.append("</v></c>");
				return;
			}
			break;
		}
		case DATE: {
			LocalDate d = PropertyType.date(value);
			if (d != null) {
				s.append("<c r=\"").append(ref).append("\" s=\"").append(DATE)
						.append("\"><v>").append(serial(d)).append("</v></c>");
				return;
			}
			break;
		}
		case CHECKBOX: {
			Boolean b = PropertyType.bool(value);
			if (b != null) {
				s.append("<c r=\"").append(ref).append("\" t=\"b\"><v>")
						.append(b.booleanValue() ? 1 : 0).append("</v></c>");
				return;
			}
			break;
		}
		default:
		}
		text(s, ref, value, 0);
	}

	private static void text(StringBuilder s, String ref, String text, int style) {
		s.append("<c r=\"").append(ref).append('"');
		if (style != 0) {
			s.append(" s=\"").append(style).append('"');
		}
		s.append(" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
				.append(DocxWriter.esc(text)).append("</t></is></c>");
	}

	private static String styles() {
		StringBuilder s = new StringBuilder(
				"<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
		s.append("<fonts count=\"2\">")
				.append("<font><sz val=\"11\"/><name val=\"Calibri\"/></font>")
				.append("<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>");
		s.append("<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill>")
				.append("<fill><patternFill patternType=\"gray125\"/></fill></fills>");
		s.append("<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>");
		s.append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>");
		s.append("<cellXfs count=\"").append(FIRST_INDENT + MAX_INDENT + 1)
				.append("\">");
		s.append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>");
		s.append("<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>");
		// 14: the local short date format
		s.append("<xf numFmtId=\"14\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>");
		for (int i = 0; i <= MAX_INDENT; i++) {
			s.append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"");
			if (i > 0) {
				s.append(" applyAlignment=\"1\"><alignment indent=\"").append(i)
						.append("\"/></xf>");
			} else {
				s.append("/>");
			}
		}
		s.append("</cellXfs>");
		s.append("<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>");
		s.append("</styleSheet>");
		return s.toString();
	}

	private void zip(OutputStream out) throws IOException {
		String r = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
		ZipOutputStream zip = new ZipOutputStream(out);
		DocxWriter.put(zip, "[Content_Types].xml",
				"<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
						+ "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
						+ "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
						+ "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
						+ "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
						+ "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
						+ "</Types>");
		DocxWriter.put(zip, "_rels/.rels",
				"<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
						+ "<Relationship Id=\"rId1\" Type=\"" + r
						+ "/officeDocument\" Target=\"xl/workbook.xml\"/>"
						+ "</Relationships>");
		DocxWriter.put(zip, "xl/workbook.xml",
				"<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\""
						+ " xmlns:r=\"" + r + "\"><sheets>"
						+ "<sheet name=\"Map\" sheetId=\"1\" r:id=\"rId1\"/>"
						+ "</sheets></workbook>");
		DocxWriter.put(zip, "xl/_rels/workbook.xml.rels",
				"<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
						+ "<Relationship Id=\"rId1\" Type=\"" + r
						+ "/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
						+ "<Relationship Id=\"rId2\" Type=\"" + r
						+ "/styles\" Target=\"styles.xml\"/>"
						+ "</Relationships>");
		DocxWriter.put(zip, "xl/worksheets/sheet1.xml", sheet());
		DocxWriter.put(zip, "xl/styles.xml", styles());
		zip.finish();
	}
}
