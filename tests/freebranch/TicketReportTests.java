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
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.Files;

import javax.swing.JPanel;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import accessories.plugins.ExportWithXSLT;
import freebranch.main.FreeBranch;
import freebranch.modes.MindMap;
import freebranch.modes.attributes.NodeAttributeTableModel;
import freebranch.view.mindmapview.IndependantMapViewCreator;
import freebranch.view.mindmapview.MapView;

/**
 * The service ticket example (doc/examples/service-ticket.mm) and its
 * report stylesheet: amounts, VAT and total are computed in the stylesheet.
 */
public class TicketReportTests extends FreeBranchTestBase {

	static final File MAP = new File("doc/examples/service-ticket.mm");

	private String report(String decimal, String grouping) throws Exception {
		mFreeBranchMain.getProperties().setProperty(
				FreeBranch.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		MapView view = new IndependantMapViewCreator().createMapViewForFile(
				MAP.getPath(), parent, mFreeBranchMain);
		MindMap map = view.getModel();
		StringWriter xml = new StringWriter();
		NodeAttributeTableModel.exportXml(map, xml);
		Transformer t = TransformerFactory.newInstance().newTransformer(
				new StreamSource(new File("accessories/ticket-report.xsl")));
		t.setParameter("decimal_separator", decimal);
		t.setParameter("grouping_separator", grouping);
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		t.transform(new StreamSource(new StringReader(xml.toString())),
				new StreamResult(out));
		return out.toString("UTF-8");
	}

	public void testAmountsAndTotals() throws Exception {
		String html = report(".", ",");
		// line amounts: Qty x Unit price
		assertTrue(html, html.indexOf(">38.50<") >= 0);
		assertTrue(html, html.indexOf(">8.40<") >= 0);
		assertTrue(html, html.indexOf(">14.70<") >= 0);
		// labour 3.5 h x 55
		assertTrue(html, html.indexOf(">192.50<") >= 0);
		// subtotal 86.50 + 192.50, VAT 22 %, total
		assertTrue(html, html.indexOf(">279.00<") >= 0);
		assertTrue(html, html.indexOf(">61.38<") >= 0);
		assertTrue(html, html.indexOf(">340.38<") >= 0);
		// header, sections, captions, signatures
		assertTrue(html, html.indexOf("Rossi Bakery") >= 0);
		assertTrue(html, html.indexOf("Diagnosis") >= 0);
		assertTrue(html, html.indexOf("<figcaption>") >= 0);
		assertTrue(html, html.indexOf("Bill of materials") >= 0);
		// billing fields are not repeated in the header
		assertTrue(html, html.indexOf(">Hourly rate<") < 0);
	}

	public void testLocalNumberFormat() throws Exception {
		String html = report(",", ".");
		assertTrue(html, html.indexOf(">340,38<") >= 0);
		assertTrue(html, html.indexOf(">1,5<") >= 0);
	}

	public void testPicturesAreEmbedded() throws Exception {
		String html = ExportWithXSLT.embedImages(report(".", ","), MAP
				.getParentFile());
		assertTrue(html.indexOf("src=\"data:image/png;base64,") >= 0);
		assertTrue(html.indexOf("src=\"pictures/") < 0);
		// kept in bin/ to look at in a browser
		Files.write(new File("bin/ticket-report.html").toPath(), html
				.getBytes("UTF-8"));
	}

	private MindMap loadMap() throws Exception {
		mFreeBranchMain.getProperties().setProperty(
				FreeBranch.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		return new IndependantMapViewCreator().createMapViewForFile(
				MAP.getPath(), parent, mFreeBranchMain).getModel();
	}

	/** File > Export > Using XSLT gets the same data as the menu exports. */
	public void testUsingXsltGetsFullData() throws Exception {
		File out = new File("bin/ticket-using-xslt.html");
		String error = new accessories.plugins.util.xslt.XmlExporter()
				.transform(loadMap(), new File("accessories/ticket-report.xsl"),
						out);
		assertNull(error, error);
		String html = new String(Files.readAllBytes(out.toPath()), "UTF-8");
		// formatted dates (DISPLAY), computed total, embedded pictures
		assertTrue(html, html.indexOf("2026-11-25") < 0);
		assertTrue(html, html.indexOf("340") >= 0);
		assertTrue(html.indexOf("src=\"data:image/png;base64,") >= 0);
	}

	private String runStylesheet(String body) throws Exception {
		File xsl = new File("bin/broken.xsl");
		Files.write(xsl.toPath(), ("<xsl:stylesheet version=\"1.0\" "
				+ "xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">\n" + body
				+ "</xsl:stylesheet>").getBytes("UTF-8"));
		return new accessories.plugins.util.xslt.XmlExporter().transform(
				loadMap(), xsl, new File("bin/broken.txt"));
	}

	public void testUsingXsltReportsStylesheetErrors() throws Exception {
		// not well-formed: the error names the line
		String error = runStylesheet("\n<xsl:template match=\"/\"><b></xsl:template>\n");
		assertNotNull(error);
		assertTrue(error, error.indexOf("line") >= 0 || error.indexOf("Line") >= 0);
		// a template calling itself for ever: reported, not a crash
		error = runStylesheet("<xsl:template match=\"/\"><xsl:call-template name=\"x\"/></xsl:template>"
				+ "<xsl:template name=\"x\"><xsl:call-template name=\"x\"/></xsl:template>");
		assertNotNull(error);
	}

	/** Map settings: the report stylesheet, never shown as content. */
	public void testMapSettingsAreHidden() throws Exception {
		MindMap map = loadMap();
		assertEquals("ticket-report.xsl", freebranch.modes.attributes.MapSettings
				.get(map, freebranch.modes.attributes.MapSettings.REPORT));
		assertEquals("ticket-report.xsl",
				freebranch.modes.mindmapmode.actions.ExportReportAction
						.reportOf(map));
		for (Object row : freebranch.modes.attributes.PropertyRows.of(
				map.getRootNode(), java.util.Locale.ENGLISH)) {
			assertFalse(((freebranch.modes.attributes.PropertyRows.Row) row).name
					.startsWith("map:"));
		}
		String md = freebranch.modes.mindmapmode.MarkdownConverter
				.toMarkdown(map.getRootNode());
		assertTrue(md, md.indexOf("map:") < 0);
		assertTrue(md, md.indexOf("| Customer | Rossi Bakery |") >= 0);
		assertTrue(report(".", ",").indexOf("map:report") < 0);
		ByteArrayOutputStream xlsx = new ByteArrayOutputStream();
		freebranch.modes.mindmapmode.XlsxWriter.write(map.getRootNode(), xlsx);
		assertTrue(new String(xlsx.toByteArray(), "ISO-8859-1")
				.indexOf("map:report") < 0);
	}

	public void testEmbedImagesKeepsWebAndMissingPictures() {
		String html = "<img src=\"https://example.org/a.png\"><img src=\"nope.png\">";
		assertEquals(html, ExportWithXSLT.embedImages(html, new File(".")));
	}
}
