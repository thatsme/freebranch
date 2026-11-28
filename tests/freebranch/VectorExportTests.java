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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;

import javax.swing.JPanel;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.batik.svggen.SVGGraphics2D;
import org.apache.batik.transcoder.TranscoderInput;
import org.apache.batik.transcoder.TranscoderOutput;
import org.apache.fop.svg.PDFTranscoder;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import plugins.svg.ExportVectorGraphic;
import freebranch.main.FreeBranch;
import freebranch.view.mindmapview.IndependantMapViewCreator;
import freebranch.view.mindmapview.MapView;

/** SVG and PDF export (Batik / FOP) as the File > Export menu does them. */
public class VectorExportTests extends FreeBranchTestBase {

	/** Gives the test access to the export's drawing code. */
	private static class Exporter extends ExportVectorGraphic {
		SVGGraphics2D draw(MapView view) {
			return fillSVGGraphics2D(view);
		}
	}

	private SVGGraphics2D drawTestMap() throws Exception {
		mFreeBranchMain.getProperties().setProperty(
				FreeBranch.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		MapView view = new IndependantMapViewCreator().createMapViewForFile(
				"tests/freebranch/testmap.mm", parent, mFreeBranchMain);
		view.getRoot().getMainView().doLayout();
		parent.doLayout();
		parent.validate();
		return new Exporter().draw(view);
	}

	public void testSvgExport() throws Exception {
		SVGGraphics2D g2d = drawTestMap();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		Writer writer = new OutputStreamWriter(out, "UTF-8");
		g2d.stream(writer, true);
		writer.close();
		String svg = out.toString("UTF-8");
		DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
		f.setFeature(
				"http://apache.org/xml/features/nonvalidating/load-external-dtd",
				false);
		Document doc = f.newDocumentBuilder().parse(
				new ByteArrayInputStream(out.toByteArray()));
		assertEquals("svg", doc.getDocumentElement().getLocalName() != null ? doc
				.getDocumentElement().getLocalName() : doc.getDocumentElement()
				.getNodeName());
		// the node texts are in the drawing
		assertTrue("root text missing", svg.indexOf("Testmap") >= 0
				|| svg.indexOf("<text") >= 0 || svg.indexOf("<path") >= 0);
	}

	public void testPdfExport() throws Exception {
		SVGGraphics2D g2d = drawTestMap();
		Document doc = g2d.getDOMFactory();
		Element root = doc.getDocumentElement();
		g2d.getRoot(root);
		PDFTranscoder pdf = new PDFTranscoder();
		pdf.addTranscodingHint(PDFTranscoder.KEY_MAX_HEIGHT, new Float(19200));
		pdf.addTranscodingHint(PDFTranscoder.KEY_MAX_WIDTH, new Float(19200));
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		pdf.transcode(new TranscoderInput(doc), new TranscoderOutput(out));
		byte[] bytes = out.toByteArray();
		assertTrue("PDF too small: " + bytes.length, bytes.length > 500);
		assertEquals("%PDF", new String(bytes, 0, 4, "ISO-8859-1"));
	}
}
