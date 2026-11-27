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

import freemind.main.FreeMind;
import freemind.modes.MindMapNode;
import freemind.modes.mindmapmode.MarkdownConverter;
import freemind.modes.mindmapmode.MindMapController;
import freemind.view.mindmapview.IndependantMapViewCreator;
import freemind.view.mindmapview.MapView;

/**
 * Which exports keep node properties (attributes): every export runs on
 * tests/freemind/properties.mm and is checked for the property names and
 * values. testReport prints the overview.
 */
public class PropertyExportTests extends FreeMindTestBase {

	static final File MAP = new File("tests/freemind/properties.mm");

	/** Stylesheet exports, as in File > Export and Export with XSLT. */
	static final String[] XSLT = { "toxhtml.xsl", "freemind2html.xsl",
			"mm2oowriter.xsl", "mm2ooimpress.xsl", "mm2wordml_utf8.xsl",
			"mm2xls_utf8.xsl", "mm2csv.xsl", "mm2text.xsl", "mm2opml.xsl",
			"mm2latex.xsl", "mm2latexartcl.xsl", "mm2latexbook.xsl",
			"mm2twiki.xsl", "mm2twiki_headings.xsl", "mm2tjitasks.xsl",
			"mm2tjiresources.xsl", "mm2msp_utf8.xsl", "mm2tsk.xsl",
			"mm2xbel.xsl", "tohtml.xsl", "mm2html.xsl" };

	/** What a complete export contains: names and values. */
	static final String[][] CHECKS = { { "name", "Owner" },
			{ "text", "Anna" }, { "choice", "in progress" },
			{ "number", "6500|6,500|6.500" },
			{ "date", "2026-12-10|Dec 10, 2026|10.12.2026|12/10/26" },
			{ "link", "https://example.org/spec" } };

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
		for (String xsl : XSLT) {
			String out;
			try {
				out = transform(xsl);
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

	static String transform(String xsl) throws Exception {
		Transformer t = TransformerFactory.newInstance().newTransformer(
				new StreamSource(new File("accessories", xsl)));
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		t.transform(new StreamSource(MAP), new StreamResult(out));
		return out.toString("UTF-8");
	}

	MindMapNode load() throws Exception {
		mFreeMindMain.getProperties().setProperty(
				FreeMind.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		MapView view = new IndependantMapViewCreator().createMapViewForFile(
				MAP.getPath(), parent, mFreeMindMain);
		return view.getModel().getRootNode();
	}

	static String read(File f) throws Exception {
		return new String(Files.readAllBytes(f.toPath()), "UTF-8");
	}
}
