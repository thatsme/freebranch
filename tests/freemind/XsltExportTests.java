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

package tests.freemind;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.ErrorListener;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import junit.framework.TestCase;

import org.w3c.dom.Document;

/**
 * Runs every export and import stylesheet in accessories/ the way
 * ExportWithXSLT does, on the bundled documentation map, which uses most map
 * features.
 */
public class XsltExportTests extends TestCase {

	private static final File MAP = new File("doc/freemind.mm");
	private static final File DIR = new File("accessories");

	/** Stylesheets that convert maps to something else. */
	private static final String[] EXPORTS = { "freemind2applet.xsl",
			"freemind2flash.xsl", "freemind2html.xsl", "mm2csv.xsl",
			"mm2html.xsl", "mm2latex.xsl", "mm2latexartcl.xsl",
			"mm2latexbook.xsl", "mm2msp_utf8.xsl",
			"mm2ooimpress.manifest.xsl", "mm2ooimpress.xsl",
			"mm2oowriter.manifest.xsl", "mm2oowriter.xsl", "mm2opml.xsl",
			"mm2text.xsl", "mm2tjiresources.xsl", "mm2tjitasks.xsl",
			"mm2tsk.xsl", "mm2twiki.xsl", "mm2twiki_headings.xsl",
			"mm2wordml_utf8.xsl", "mm2xbel.xsl", "mm2xls_utf8.xsl",
			"tohtml.xsl", "toxhtml.xsl" };

	/** Exports whose result must be well-formed XML. */
	private static final String[] XML_RESULTS = { "mm2ooimpress.manifest.xsl",
			"mm2ooimpress.xsl", "mm2oowriter.manifest.xsl", "mm2oowriter.xsl",
			"mm2opml.xsl", "mm2wordml_utf8.xsl", "mm2xbel.xsl",
			"mm2xls_utf8.xsl", "mm2msp_utf8.xsl", "toxhtml.xsl" };

	public void testEveryExportRuns() throws Exception {
		List problems = new ArrayList();
		for (int i = 0; i < EXPORTS.length; i++) {
			String xsl = EXPORTS[i];
			try {
				byte[] out = transform(xsl, read(MAP));
				if (out.length == 0) {
					problems.add(xsl + ": empty result");
				} else if (contains(XML_RESULTS, xsl)) {
					parse(out);
				}
			} catch (Exception e) {
				problems.add(xsl + ": " + e);
			}
		}
		assertTrue(problems.toString(), problems.isEmpty());
	}

	public void testOpmlRoundTripKeepsAllNodes() throws Exception {
		Document original = parse(read(MAP));
		byte[] opml = transform("mm2opml.xsl", read(MAP));
		Document exported = parse(opml);
		Document back = parse(transform("opml2mm.xsl", opml));
		assertEquals(count(original, "node"), count(back, "node"));
		// title is the root text, not a fixed sample title
		String title = exported.getElementsByTagName("title").item(0)
				.getTextContent();
		String firstOutline = ((org.w3c.dom.Element) exported
				.getElementsByTagName("outline").item(0)).getAttribute("text");
		assertTrue(title, title.length() > 0);
		assertEquals(firstOutline, title);
		assertEquals(countAttribute(original, "node", "LINK"), countAttribute(
				back, "node", "LINK"));
		int notes = 0;
		org.w3c.dom.NodeList rich = original.getElementsByTagName("richcontent");
		for (int i = 0; i < rich.getLength(); i++) {
			if ("NOTE".equals(((org.w3c.dom.Element) rich.item(i))
					.getAttribute("TYPE"))) {
				notes++;
			}
		}
		assertEquals(notes, countAttribute(exported, "outline", "_note"));
		// formatted nodes keep their text
		assertEquals(0, countEmptyText(exported));
	}

	private static int countAttribute(Document doc, String element,
			String attribute) {
		org.w3c.dom.NodeList list = doc.getElementsByTagName(element);
		int n = 0;
		for (int i = 0; i < list.getLength(); i++) {
			if (((org.w3c.dom.Element) list.item(i)).hasAttribute(attribute)) {
				n++;
			}
		}
		return n;
	}

	private static int countEmptyText(Document opml) {
		org.w3c.dom.NodeList list = opml.getElementsByTagName("outline");
		int n = 0;
		for (int i = 0; i < list.getLength(); i++) {
			org.w3c.dom.Element outline = (org.w3c.dom.Element) list.item(i);
			// picture-only nodes are exported as type="img"
			if (outline.getAttribute("text").trim().length() == 0
					&& !"img".equals(outline.getAttribute("type"))) {
				n++;
			}
		}
		return n;
	}

	public void testXbelRoundTripKeepsAllNodes() throws Exception {
		byte[] xbel = transform("mm2xbel.xsl", read(MAP));
		Document exported = parse(xbel);
		int entries = count(exported, "folder") + count(exported, "bookmark");
		byte[] back = transform("xbel2mm.xsl", xbel);
		// the root becomes the xbel title; every other node an entry
		assertEquals(entries + 1, count(parse(back), "node"));
	}

	private static byte[] transform(String xsl, byte[] input) throws Exception {
		TransformerFactory factory = TransformerFactory.newInstance();
		final List errors = new ArrayList();
		ErrorListener listener = new ErrorListener() {
			public void warning(TransformerException e) {
			}

			public void error(TransformerException e) {
				errors.add(e.getMessageAndLocation());
			}

			public void fatalError(TransformerException e)
					throws TransformerException {
				throw e;
			}
		};
		factory.setErrorListener(listener);
		Transformer t = factory.newTransformer(new StreamSource(new File(DIR,
				xsl)));
		t.setErrorListener(listener);
		// the parameters ExportWithXSLT sets
		t.setParameter("destination_dir", "export_files/");
		t.setParameter("area_code", "");
		t.setParameter("folding_type", "html_export_fold_currently_folded");
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		t.transform(new StreamSource(new ByteArrayInputStream(input)),
				new StreamResult(out));
		if (!errors.isEmpty()) {
			throw new Exception(errors.toString());
		}
		return out.toByteArray();
	}

	private static Document parse(byte[] xml) throws Exception {
		DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
		f.setNamespaceAware(true);
		// never fetch DTDs from the network while checking results
		f.setFeature(
				"http://apache.org/xml/features/nonvalidating/load-external-dtd",
				false);
		return f.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
	}

	private static int count(Document doc, String element) {
		return doc.getElementsByTagNameNS("*", element).getLength();
	}

	private static byte[] read(File f) throws Exception {
		return java.nio.file.Files.readAllBytes(f.toPath());
	}

	private static boolean contains(String[] list, String s) {
		for (int i = 0; i < list.length; i++) {
			if (list[i].equals(s)) {
				return true;
			}
		}
		return false;
	}
}
