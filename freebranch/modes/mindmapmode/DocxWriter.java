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
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import freebranch.main.HtmlTools;
import freebranch.modes.MindMapNode;
import freebranch.modes.attributes.PropertyRows;
import freebranch.modes.attributes.PropertyType;

/**
 * A branch as a Word document (.docx, Office Open XML): the root as title,
 * the next three levels as headings (Heading 1-3, so Word's navigation and
 * table of contents work), deeper levels as indented items. Notes become
 * paragraphs, links hyperlinks, and each node's properties a small table
 * (formatted values, totals in italics).
 */
public final class DocxWriter {

	private static final int HEADING_LEVELS = 3;

	private final Locale mLocale;
	private final StringBuilder mBody = new StringBuilder();
	/** Hyperlink targets; the relation id is "rIdL" + index. */
	private final List<String> mLinks = new ArrayList<>();
	private int mTables;

	private DocxWriter(Locale locale) {
		mLocale = locale;
	}

	/** Writes the branch below (and including) root as .docx. */
	public static void write(MindMapNode root, OutputStream out, Locale locale)
			throws IOException {
		DocxWriter w = new DocxWriter(locale);
		w.node(root, 0);
		w.zip(out);
	}

	// ------------------------------------------------------------------
	// content

	private void node(MindMapNode node, int depth) {
		String text = text(node);
		String style;
		int indent = 0;
		if (depth == 0) {
			style = "Title";
		} else if (depth <= HEADING_LEVELS) {
			style = "Heading" + depth;
		} else {
			style = "FMItem";
			indent = 360 * (depth - HEADING_LEVELS);
			text = "• " + text;
		}
		mBody.append("<w:p><w:pPr><w:pStyle w:val=\"").append(style)
				.append("\"/>");
		if (indent > 0) {
			mBody.append("<w:ind w:left=\"").append(indent).append("\"/>");
		}
		mBody.append("</w:pPr>");
		String link = node.getLink();
		if (link != null && link.length() > 0 && !link.startsWith("#")) {
			mLinks.add(link);
			mBody.append("<w:hyperlink r:id=\"rIdL").append(mLinks.size() - 1)
					.append("\">").append(run(text, "Hyperlink", false))
					.append("</w:hyperlink>");
		} else {
			mBody.append(run(text, null, false));
		}
		mBody.append("</w:p>");
		properties(node, indent);
		note(node, indent);
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			node((MindMapNode) it.next(), depth + 1);
		}
	}

	private void note(MindMapNode node, int indent) {
		String note = node.getNoteText();
		if (note == null) {
			return;
		}
		String plain = HtmlTools.htmlToPlain(note).replace("\r", "").trim();
		if (plain.isEmpty()) {
			return;
		}
		for (String paragraph : plain.split("\n\\s*\n")) {
			mBody.append("<w:p><w:pPr>");
			if (indent > 0) {
				mBody.append("<w:ind w:left=\"").append(indent).append("\"/>");
			}
			mBody.append("</w:pPr>");
			String[] lines = paragraph.trim().split("\n");
			for (int i = 0; i < lines.length; i++) {
				if (i > 0) {
					mBody.append("<w:r><w:br/></w:r>");
				}
				mBody.append(run(lines[i].trim(), null, false));
			}
			mBody.append("</w:p>");
		}
	}

	private void properties(MindMapNode node, int indent) {
		List<PropertyRows.Row> rows = PropertyRows.of(node, mLocale);
		if (rows.isEmpty()) {
			return;
		}
		mTables++;
		mBody.append("<w:tbl><w:tblPr><w:tblStyle w:val=\"FMProperties\"/>")
				.append("<w:tblW w:w=\"0\" w:type=\"auto\"/>");
		if (indent > 0) {
			mBody.append("<w:tblInd w:w=\"").append(indent)
					.append("\" w:type=\"dxa\"/>");
		}
		mBody.append("<w:tblBorders>");
		for (String side : new String[] { "top", "left", "bottom", "right",
				"insideH", "insideV" }) {
			mBody.append("<w:").append(side).append(
					" w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"C0C0C0\"/>");
		}
		mBody.append("</w:tblBorders><w:tblCellMar>")
				.append("<w:left w:w=\"100\" w:type=\"dxa\"/>")
				.append("<w:right w:w=\"100\" w:type=\"dxa\"/>")
				.append("</w:tblCellMar></w:tblPr>")
				.append("<w:tblGrid><w:gridCol w:w=\"2400\"/>")
				.append("<w:gridCol w:w=\"4800\"/></w:tblGrid>");
		for (PropertyRows.Row row : rows) {
			mBody.append("<w:tr>");
			cell(row.name, 2400, "666666", false, false);
			cell(row.value, 4800, row.total ? "666666" : null, row.total,
					row.type == PropertyType.NUMBER);
			mBody.append("</w:tr>");
		}
		mBody.append("</w:tbl>");
		// a little space after the table
		mBody.append("<w:p><w:pPr><w:spacing w:after=\"0\"/></w:pPr></w:p>");
	}

	private void cell(String text, int width, String color, boolean italic,
			boolean right) {
		mBody.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(width)
				.append("\" w:type=\"dxa\"/></w:tcPr><w:p><w:pPr>")
				.append("<w:spacing w:before=\"20\" w:after=\"20\"/>");
		if (right) {
			mBody.append("<w:jc w:val=\"right\"/>");
		}
		mBody.append("</w:pPr><w:r><w:rPr>");
		if (italic) {
			mBody.append("<w:i/>");
		}
		if (color != null) {
			mBody.append("<w:color w:val=\"").append(color).append("\"/>");
		}
		mBody.append("<w:sz w:val=\"20\"/></w:rPr><w:t xml:space=\"preserve\">")
				.append(esc(text)).append("</w:t></w:r></w:p></w:tc>");
	}

	private static String run(String text, String style, boolean italic) {
		StringBuilder r = new StringBuilder("<w:r>");
		if (style != null || italic) {
			r.append("<w:rPr>");
			if (style != null) {
				r.append("<w:rStyle w:val=\"").append(style).append("\"/>");
			}
			if (italic) {
				r.append("<w:i/>");
			}
			r.append("</w:rPr>");
		}
		r.append("<w:t xml:space=\"preserve\">").append(esc(text))
				.append("</w:t></w:r>");
		return r.toString();
	}

	/** Node text as one line (formatted nodes as plain text). */
	static String text(MindMapNode node) {
		String raw = node.getText();
		String plain = raw != null && raw.trim().startsWith("<html>") ? HtmlTools
				.htmlToPlain(raw) : node.getPlainTextContent();
		return plain == null ? "" : plain.replaceAll("\\s+", " ").trim();
	}

	static String esc(String s) {
		StringBuilder b = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
			case '&':
				b.append("&amp;");
				break;
			case '<':
				b.append("&lt;");
				break;
			case '>':
				b.append("&gt;");
				break;
			case '"':
				b.append("&quot;");
				break;
			default:
				// characters XML 1.0 does not allow are left out
				if (c >= 0x20 || c == '\t' || c == '\n' || c == '\r') {
					b.append(c);
				}
			}
		}
		return b.toString();
	}

	// ------------------------------------------------------------------
	// package

	private static final String W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main";
	private static final String R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";

	private void zip(OutputStream out) throws IOException {
		ZipOutputStream zip = new ZipOutputStream(out);
		put(zip, "[Content_Types].xml",
				"<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
						+ "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
						+ "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
						+ "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>"
						+ "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>"
						+ "</Types>");
		put(zip, "_rels/.rels",
				"<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
						+ "<Relationship Id=\"rId1\" Type=\"" + R
						+ "/officeDocument\" Target=\"word/document.xml\"/>"
						+ "</Relationships>");
		StringBuilder rels = new StringBuilder(
				"<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
						+ "<Relationship Id=\"rIdS\" Type=\"" + R
						+ "/styles\" Target=\"styles.xml\"/>");
		for (int i = 0; i < mLinks.size(); i++) {
			rels.append("<Relationship Id=\"rIdL").append(i).append("\" Type=\"")
					.append(R).append("/hyperlink\" Target=\"")
					.append(esc(mLinks.get(i)))
					.append("\" TargetMode=\"External\"/>");
		}
		rels.append("</Relationships>");
		put(zip, "word/_rels/document.xml.rels", rels.toString());
		put(zip, "word/document.xml", "<w:document xmlns:w=\"" + W
				+ "\" xmlns:r=\"" + R + "\"><w:body>" + mBody
				+ "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/>"
				+ "<w:pgMar w:top=\"1418\" w:right=\"1418\" w:bottom=\"1134\""
				+ " w:left=\"1418\" w:header=\"709\" w:footer=\"709\""
				+ " w:gutter=\"0\"/></w:sectPr></w:body></w:document>");
		put(zip, "word/styles.xml", styles());
		zip.finish();
	}

	private static String styles() {
		StringBuilder s = new StringBuilder("<w:styles xmlns:w=\"" + W + "\">");
		s.append("<w:docDefaults><w:rPrDefault><w:rPr>")
				.append("<w:rFonts w:ascii=\"Calibri\" w:hAnsi=\"Calibri\" w:eastAsia=\"Calibri\" w:cs=\"Calibri\"/>")
				.append("<w:sz w:val=\"22\"/><w:lang w:val=\"en-US\"/></w:rPr></w:rPrDefault>")
				.append("<w:pPrDefault><w:pPr><w:spacing w:after=\"120\" w:line=\"264\" w:lineRule=\"auto\"/>")
				.append("</w:pPr></w:pPrDefault></w:docDefaults>");
		s.append("<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\">")
				.append("<w:name w:val=\"Normal\"/><w:qFormat/></w:style>");
		s.append("<w:style w:type=\"paragraph\" w:styleId=\"Title\"><w:name w:val=\"Title\"/>")
				.append("<w:basedOn w:val=\"Normal\"/><w:next w:val=\"Normal\"/><w:qFormat/>")
				.append("<w:pPr><w:spacing w:after=\"240\"/></w:pPr>")
				.append("<w:rPr><w:sz w:val=\"52\"/><w:color w:val=\"1F2937\"/></w:rPr></w:style>");
		int[] sizes = { 32, 26, 23 };
		String[] colors = { "2563EB", "1F2937", "374151" };
		for (int i = 1; i <= HEADING_LEVELS; i++) {
			s.append("<w:style w:type=\"paragraph\" w:styleId=\"Heading").append(i)
					.append("\"><w:name w:val=\"heading ").append(i).append("\"/>")
					.append("<w:basedOn w:val=\"Normal\"/><w:next w:val=\"Normal\"/><w:qFormat/>")
					.append("<w:pPr><w:keepNext/><w:spacing w:before=\"")
					.append(i == 1 ? 360 : 240).append("\" w:after=\"80\"/>")
					.append("<w:outlineLvl w:val=\"").append(i - 1).append("\"/></w:pPr>")
					.append("<w:rPr><w:b/><w:sz w:val=\"").append(sizes[i - 1])
					.append("\"/><w:color w:val=\"").append(colors[i - 1])
					.append("\"/></w:rPr></w:style>");
		}
		s.append("<w:style w:type=\"paragraph\" w:styleId=\"FMItem\"><w:name w:val=\"Map item\"/>")
				.append("<w:basedOn w:val=\"Normal\"/><w:pPr><w:spacing w:after=\"60\"/></w:pPr></w:style>");
		s.append("<w:style w:type=\"character\" w:styleId=\"Hyperlink\"><w:name w:val=\"Hyperlink\"/>")
				.append("<w:rPr><w:color w:val=\"2563EB\"/><w:u w:val=\"single\"/></w:rPr></w:style>");
		s.append("<w:style w:type=\"table\" w:styleId=\"FMProperties\"><w:name w:val=\"Properties\"/></w:style>");
		s.append("</w:styles>");
		return s.toString();
	}

	static void put(ZipOutputStream zip, String name, String xml)
			throws IOException {
		zip.putNextEntry(new ZipEntry(name));
		zip.write(("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" + xml)
				.getBytes(StandardCharsets.UTF_8));
		zip.closeEntry();
	}
}
