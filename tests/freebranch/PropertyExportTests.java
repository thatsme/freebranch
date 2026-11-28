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

package tests.freebranch;

import java.awt.Rectangle;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.StringWriter;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import freebranch.main.FreeBranch;
import freebranch.modes.MindMapNode;
import freebranch.modes.mindmapmode.MarkdownConverter;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.view.mindmapview.IndependantMapViewCreator;
import freebranch.view.mindmapview.MapView;

/**
 * Which exports keep node properties (attributes): every export runs on
 * tests/freebranch/properties.mm and is checked for the property names and
 * values. testReport prints the overview.
 */
public class PropertyExportTests extends FreeBranchTestBase {

	static final File MAP = new File("tests/freebranch/properties.mm");

	/** Stylesheet exports, as in File > Export and Export with XSLT. */
	static final String[] XSLT = { "freebranch2html.xsl",
			"mm2oowriter.xsl", "mm2ooimpress.xsl",
			"mm2csv.xsl", "mm2text.xsl", "mm2opml.xsl",
			"mm2latex.xsl", "mm2latexartcl.xsl", "mm2latexbook.xsl",
			"mm2tjitasks.xsl", "mm2tjiresources.xsl", "mm2msp_utf8.xsl" };

	/** What a complete export contains: names and values. */
	static final String[][] CHECKS = { { "name", "Owner" },
			{ "text", "Anna" }, { "choice", "in progress" },
			{ "number", "6500|6,500|6.500" },
			{ "date", "2026-12-10|Dec 10, 2026|10.12.2026|12/10/26|"
					+ localDates() },
			{ "link", "https://example.org/spec" } };

	/**
	 * The test date as this computer's locale writes it (e.g. "10 Dec 2026"
	 * in en-GB), so the check passes in any region setting.
	 */
	static String localDates() {
		java.util.Date d = new java.util.GregorianCalendar(2026,
				java.util.Calendar.DECEMBER, 10).getTime();
		StringBuilder b = new StringBuilder();
		for (int style : new int[] { java.text.DateFormat.SHORT,
				java.text.DateFormat.MEDIUM, java.text.DateFormat.LONG }) {
			if (b.length() > 0) {
				b.append('|');
			}
			b.append(java.text.DateFormat.getDateInstance(style).format(d));
		}
		return b.toString();
	}

	public void testReport() throws Exception {
		List<String> lines = new ArrayList<>();
		StringBuilder header = new StringBuilder(String.format("%-24s",
				"export"));
		for (String[] c : CHECKS) {
			header.append(String.format("%-8s", c[0]));
		}
		lines.add(header.toString());
		lines.add(row("Markdown (Java)", markdown()));
		lines.add(row("HTML (Java)", html()));
		lines.add(row("Word .docx (Java)", docx().get("word/document.xml")));
		lines.add(row("Excel .xlsx (Java)", xlsx().get(
				"xl/worksheets/sheet1.xml")));
		for (String xsl : XSLT) {
			String out;
			try {
				out = transform(xsl, exportXml());
			} catch (Exception e) {
				out = "";
				xsl = xsl + " (error)";
			}
			lines.add(row(xsl, out));
		}
		System.out.println("PROPERTY EXPORT REPORT");
		for (String l : lines) {
			System.out.println(l);
		}
	}

	/** Exports that must keep every property. */
	public void testFixedExportsKeepProperties() throws Exception {
		assertAll("Markdown", markdown());
		String html = html();
		assertAll("HTML", html);
		// documents show the total of the nodes below
		assertTrue(html, has(html, "Σ 10,500|Σ 10.500|&#931; 10,500|&#931; 10.500"));
	}

	static void assertAll(String export, String out) {
		for (String[] c : CHECKS) {
			assertTrue(export + " lacks " + c[0] + ":\n" + out, has(out, c[1]));
		}
	}

	static String row(String name, String out) {
		StringBuilder b = new StringBuilder(String.format("%-24s", name));
		for (String[] c : CHECKS) {
			b.append(String.format("%-8s", has(out, c[1]) ? "yes" : "-"));
		}
		return b.toString();
	}

	static boolean has(String out, String alternatives) {
		for (String a : alternatives.split("\\|")) {
			if (out.contains(a)) {
				return true;
			}
		}
		return false;
	}

	String markdown() throws Exception {
		return MarkdownConverter.toMarkdown(load());
	}

	String html() throws Exception {
		StringWriter w = new StringWriter();
		List<MindMapNode> nodes = new ArrayList<>();
		nodes.add(load());
		MindMapController.saveHTML(nodes, w);
		return w.toString();
	}

	/** The XML FreeBranch gives export stylesheets (formatted values, totals). */
	String exportXml() throws Exception {
		StringWriter w = new StringWriter();
		freebranch.modes.attributes.NodeAttributeTableModel.exportXml(load()
				.getMap(), w);
		return w.toString();
	}

	static String transform(String xsl, String mapXml) throws Exception {
		Transformer t = TransformerFactory.newInstance().newTransformer(
				new StreamSource(new File("accessories", xsl)));
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		t.transform(new StreamSource(new java.io.StringReader(mapXml)),
				new StreamResult(out));
		return out.toString("UTF-8");
	}

	public void testExportXmlHasFormattedValuesAndTotals() throws Exception {
		String xml = exportXml();
		assertTrue(xml, xml.indexOf("DISPLAY=\"") >= 0);
		assertTrue(xml, java.util.regex.Pattern.compile(
				"<total [^>]*NAME=\"Budget\"").matcher(xml).find());
		// saving the map is unchanged
		StringWriter saved = new StringWriter();
		load().getMap().getFilteredXml(saved);
		assertTrue(saved.toString().indexOf("DISPLAY=") < 0);
		assertTrue(saved.toString().indexOf("<total") < 0);
	}

	public void testCsvHasOneColumnPerProperty() throws Exception {
		String csv = transform("mm2csv.xsl", exportXml()).replace("\r", "");
		String[] lines = csv.split("\n");
		// two level columns, then the properties
		assertEquals(csv, ",,Owner,Status,Approved,Spec,Due,Budget", lines[0]);
		assertEquals(csv,
				"Website relaunch,,Anna,in progress,true,https://example.org/spec,,",
				lines[1]);
		assertEquals(csv, ",Development,,,,,2026-12-10,6500", lines[3]);
	}

	public void testCsvQuotesWhenNeeded() throws Exception {
		String csv = transform("mm2csv.xsl",
				"<map><node TEXT=\"a, b\"><node TEXT='say \"hi\"'/></node></map>");
		assertEquals("\"a, b\"\n,\"say \"\"hi\"\"\"\n", csv.replace("\r", ""));
	}

	public void testTextListsProperties() throws Exception {
		String text = transform("mm2text.xsl", exportXml()).replace("\r", "");
		assertAll("Text", text);
		assertTrue(text, text.indexOf("\n    Owner: Anna\n") >= 0);
		assertTrue(text, text.indexOf("\n1.2 Development\n") >= 0);
	}

	public void testImpressSlidesListProperties() throws Exception {
		String odp = transform("mm2ooimpress.xsl", exportXml());
		assertAll("Impress", odp);
		assertTrue(odp, odp.indexOf("Owner: Anna") >= 0);
		parseXml(odp);
	}

	public void testOpmlKeepsPropertiesBothWays() throws Exception {
		String opml = transform("mm2opml.xsl", exportXml());
		assertTrue(opml, opml.indexOf("Owner=\"Anna\"") >= 0);
		assertTrue(opml, opml.indexOf("Due=\"2026-12-10\"") >= 0);
		// names that are not XML names: characters replaced
		String odd = transform("mm2opml.xsl", "<map><node TEXT=\"x\">"
				+ "<attribute NAME=\"Unit price\" VALUE=\"3\"/>"
				+ "<attribute NAME=\"2nd\" VALUE=\"b\"/>"
				+ "<attribute NAME=\"text\" VALUE=\"ignored\"/></node></map>");
		assertTrue(odd, odd.indexOf("Unit_price=\"3\"") >= 0);
		assertTrue(odd, odd.indexOf("_2nd=\"b\"") >= 0);
		assertTrue(odd, odd.indexOf("ignored") < 0);
		String back = transform("opml2mm.xsl", opml);
		assertTrue(back, hasAttribute(back, "Owner", "Anna"));
		assertTrue(back, hasAttribute(back, "Budget", "6500"));
	}

	/** File > Import > OPML: an outline from another program. */
	public void testOpmlImport() throws Exception {
		File opml = new File("bin/import-test.opml");
		Files.write(opml.toPath(), ("<?xml version=\"1.0\"?><opml version=\"2.0\">"
				+ "<head><title>Plan</title></head><body>"
				+ "<outline text=\"Plan\"><outline text=\"Task\" Due=\"2026-12-10\""
				+ " _note=\"Call the customer\"/></outline></body></opml>")
				.getBytes("UTF-8"));
		String map = new String(accessories.plugins.ImportOpml.toMap(opml,
				new File("accessories/opml2mm.xsl").toURI().toURL()), "UTF-8");
		assertTrue(map, map.indexOf("TEXT=\"Task\"") >= 0);
		assertTrue(map, hasAttribute(map, "Due", "2026-12-10"));
		assertTrue(map, map.indexOf("Call the customer") >= 0);
	}

	public void testLatexHasEscapedPropertyTables() throws Exception {
		for (String xsl : new String[] { "mm2latex.xsl", "mm2latexartcl.xsl",
				"mm2latexbook.xsl" }) {
			String tex = transform(xsl, "<map><node TEXT=\"Root\"><node TEXT=\"A\">"
					+ "<attribute NAME=\"Cost_center\" VALUE=\"R&amp;D 50%\"/>"
					+ "<attribute NAME=\"NoHeading\" VALUE=\"x\"/>"
					+ "<node TEXT=\"B\"/></node></node></map>");
			assertTrue(xsl + tex, tex.indexOf("\\begin{tabular}{ll}") >= 0);
			assertTrue(xsl + tex, tex.indexOf("Cost\\_center & R\\&D 50\\% \\\\") >= 0);
			assertTrue(xsl + tex, tex.indexOf("NoHeading &") < 0);
		}
		String tex = transform("mm2latex.xsl", exportXml());
		assertTrue(tex, tex.indexOf("\\emph{$\\Sigma$ 10,500}") >= 0
				|| tex.indexOf("\\emph{$\\Sigma$ 10.500}") >= 0);
	}

	public void testMsProjectUsesCommonProperties() throws Exception {
		String xml = transform("mm2msp_utf8.xsl", exportXml());
		assertTrue(xml, xml.indexOf("<Finish>2026-12-10T17:00:00</Finish>") >= 0);
		// Design is done
		assertTrue(xml, xml.indexOf("<PercentComplete>100</PercentComplete>") >= 0);
		assertTrue(xml, xml.indexOf("Owner: Anna") >= 0);
		parseXml(xml);
	}

	/** An &lt;attribute&gt; element with this name and value (any order). */
	static boolean hasAttribute(String xml, String name, String value) {
		return xml.indexOf("<attribute NAME=\"" + name + "\" VALUE=\"" + value
				+ "\"/>") >= 0
				|| xml.indexOf("<attribute VALUE=\"" + value + "\" NAME=\""
						+ name + "\"/>") >= 0;
	}

	static void parseXml(String xml) throws Exception {
		javax.xml.parsers.DocumentBuilderFactory.newInstance()
				.newDocumentBuilder().parse(
						new java.io.ByteArrayInputStream(xml.getBytes("UTF-8")));
	}

	/** The parts of a written Office file: name to XML text. */
	static java.util.Map<String, String> unzip(byte[] zip) throws Exception {
		java.util.Map<String, String> parts = new java.util.HashMap<>();
		try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(
				new java.io.ByteArrayInputStream(zip))) {
			for (java.util.zip.ZipEntry e; (e = in.getNextEntry()) != null;) {
				String xml = new String(in.readAllBytes(), "UTF-8");
				parseXml(xml); // every part is well-formed
				parts.put(e.getName(), xml);
			}
		}
		return parts;
	}

	java.util.Map<String, String> docx() throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		freebranch.modes.mindmapmode.DocxWriter.write(load(), out,
				java.util.Locale.getDefault());
		// kept in bin/ to open in Word by hand
		Files.write(new File("bin/export-test.docx").toPath(), out.toByteArray());
		return unzip(out.toByteArray());
	}

	java.util.Map<String, String> xlsx() throws Exception {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		freebranch.modes.mindmapmode.XlsxWriter.write(load(), out);
		Files.write(new File("bin/export-test.xlsx").toPath(), out.toByteArray());
		return unzip(out.toByteArray());
	}

	public void testWordDocument() throws Exception {
		java.util.Map<String, String> parts = docx();
		for (String part : new String[] { "[Content_Types].xml", "_rels/.rels",
				"word/document.xml", "word/styles.xml",
				"word/_rels/document.xml.rels" }) {
			assertTrue(part, parts.containsKey(part));
		}
		String doc = parts.get("word/document.xml");
		assertAll("Word", doc);
		assertTrue(doc, doc.indexOf("<w:pStyle w:val=\"Title\"/>") >= 0);
		assertTrue(doc, doc.indexOf("<w:pStyle w:val=\"Heading1\"/>") >= 0);
		assertTrue(doc, doc.indexOf("<w:tbl>") >= 0);
		assertTrue(doc, has(doc, "Σ 10,500|Σ 10.500"));
		// the link property is text; the document has no hyperlink nodes
		assertTrue(parts.get("word/_rels/document.xml.rels").indexOf(
				"styles.xml") >= 0);
	}

	public void testExcelWorkbookHasTypedCells() throws Exception {
		java.util.Map<String, String> parts = xlsx();
		String sheet = parts.get("xl/worksheets/sheet1.xml");
		assertTrue(parts.containsKey("xl/workbook.xml"));
		assertTrue(parts.containsKey("xl/styles.xml"));
		// header: Level, Node, then the properties in order of first use
		assertTrue(sheet, sheet.indexOf(">Level</t>") >= 0);
		assertTrue(sheet, sheet.indexOf(">Owner</t>") >= 0);
		// Development (row 4): Due as a date, Budget as a number
		long serial = java.time.temporal.ChronoUnit.DAYS.between(
				java.time.LocalDate.of(1899, 12, 30),
				java.time.LocalDate.of(2026, 12, 10));
		assertTrue(sheet, sheet.indexOf("<v>" + serial + "</v>") >= 0);
		assertTrue(sheet, sheet.indexOf("><v>6500</v></c>") >= 0);
		// Approved = yes: a boolean cell
		assertTrue(sheet, sheet.indexOf("t=\"b\"><v>1</v>") >= 0);
		// rows grouped by level
		assertTrue(sheet, sheet.indexOf("outlineLevel=\"1\"") >= 0);
		assertTrue(sheet, sheet.indexOf("<autoFilter ref=\"A1:H4\"/>") >= 0);
	}

	public void testWriterDocumentHasPropertyTables() throws Exception {
		String odt = transform("mm2oowriter.xsl", exportXml());
		assertAll("Writer", odt);
		assertTrue(odt, odt.indexOf("<table:table ") >= 0);
		assertTrue(odt, has(odt, "Σ 10,500|Σ 10.500"));
		javax.xml.parsers.DocumentBuilderFactory.newInstance()
				.newDocumentBuilder().parse(
						new java.io.ByteArrayInputStream(odt.getBytes("UTF-8")));
	}

	MindMapNode load() throws Exception {
		mFreeBranchMain.getProperties().setProperty(
				FreeBranch.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		MapView view = new IndependantMapViewCreator().createMapViewForFile(
				MAP.getPath(), parent, mFreeBranchMain);
		return view.getModel().getRootNode();
	}

	static String read(File f) throws Exception {
		return new String(Files.readAllBytes(f.toPath()), "UTF-8");
	}
}
