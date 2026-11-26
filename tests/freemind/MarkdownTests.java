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
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;

import javax.swing.JPanel;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import freemind.main.FreeMind;
import freemind.modes.MindMapNode;
import freemind.modes.mindmapmode.MarkdownConverter;
import freemind.view.mindmapview.IndependantMapViewCreator;
import freemind.view.mindmapview.MapView;

/** Markdown export, import and pasting. */
public class MarkdownTests extends FreeMindTestBase {

	private static final String SAMPLE = "# Trip\n" + "\n"
			+ "Plan for **next** summer.\n" + "\n" + "## Places\n" + "\n"
			+ "- Rome\n" + "  - Colosseum\n" + "  - [Vatican](https://example.org/v)\n"
			+ "- Florence\n" + "\n" + "## Budget\n" + "\n" + "1. Travel\n"
			+ "2. Hotels\n" + "   * cheap one\n" + "\n" + "![](pics/map.png)\n";

	public void testImportBuildsTreeFromHeadingsAndLists() throws Exception {
		Document map = parse(MarkdownConverter.toMapXml(SAMPLE, "ignored"));
		Element root = firstNode(map.getDocumentElement());
		assertEquals("Trip", root.getAttribute("TEXT"));
		// paragraph under the heading becomes its note, emphasis removed
		assertTrue(noteOf(root).indexOf("Plan for next summer.") >= 0);
		Element places = child(root, 0);
		assertEquals("Places", places.getAttribute("TEXT"));
		Element rome = child(places, 0);
		assertEquals("Rome", rome.getAttribute("TEXT"));
		assertEquals("Colosseum", child(rome, 0).getAttribute("TEXT"));
		Element vatican = child(rome, 1);
		assertEquals("Vatican", vatican.getAttribute("TEXT"));
		assertEquals("https://example.org/v", vatican.getAttribute("LINK"));
		assertEquals("Florence", child(places, 1).getAttribute("TEXT"));
		Element budget = child(root, 1);
		assertEquals("Budget", budget.getAttribute("TEXT"));
		assertEquals("Travel", child(budget, 0).getAttribute("TEXT"));
		Element hotels = child(budget, 1);
		assertEquals("cheap one", child(hotels, 0).getAttribute("TEXT"));
	}

	public void testSeveralTopItemsGetATitleRoot() throws Exception {
		Document map = parse(MarkdownConverter.toMapXml("- a\n- b\n", "Notes"));
		Element root = firstNode(map.getDocumentElement());
		assertEquals("Notes", root.getAttribute("TEXT"));
		assertEquals(2, children(root));
	}

	public void testPastedMarkdownIsRecognized() {
		assertTrue(MarkdownConverter.looksLikeMarkdown("- one\n- two"));
		assertTrue(MarkdownConverter.looksLikeMarkdown("## Title"));
		assertTrue(MarkdownConverter.looksLikeMarkdown("1. first"));
		// plain indented text keeps the classic paste
		assertFalse(MarkdownConverter.looksLikeMarkdown("one\n  two\n  three"));
		assertFalse(MarkdownConverter.looksLikeMarkdown("#hashtag"));
	}

	public void testCodeBlocksBecomeNotesVerbatim() throws Exception {
		Document map = parse(MarkdownConverter.toMapXml(
				"# Code\n\n```\n- not a list\n# not a heading\n```\n", "x"));
		Element root = firstNode(map.getDocumentElement());
		assertEquals(0, children(root));
		assertTrue(noteOf(root).indexOf("- not a list") >= 0);
	}

	public void testSpecialCharactersAreEscapedOnExport() throws Exception {
		MindMapNode root = load("<map version=\"1.0.1\"><node TEXT=\"a*b [c]\">"
				+ "<node TEXT=\"#1 item\"/></node></map>");
		String md = MarkdownConverter.toMarkdown(root);
		assertTrue(md, md.startsWith("# a\\*b \\[c\\]"));
		assertTrue(md, md.indexOf("## \\#1 item") >= 0);
	}

	public void testExportOfTestMap() throws Exception {
		MindMapNode root = loadFile("tests/freemind/testmap.mm");
		String md = MarkdownConverter.toMarkdown(root);
		assertTrue(md, md.startsWith("# Testmap"));
		assertTrue(md, md.indexOf("## This is a node") >= 0);
		assertTrue(md, md.indexOf("### and another subnode") >= 0);
	}

	public void testRoundTripKeepsStructure() throws Exception {
		MindMapNode root = load(MarkdownConverter.toMapXml(SAMPLE, "x"));
		String md = MarkdownConverter.toMarkdown(root);
		Document again = parse(MarkdownConverter.toMapXml(md, "x"));
		Document first = parse(MarkdownConverter.toMapXml(SAMPLE, "x"));
		assertEquals(md, texts(first), texts(again));
	}

	public void testHelpMapExports() throws Exception {
		MindMapNode root = loadFile("doc/freemind.mm");
		String md = MarkdownConverter.toMarkdown(root);
		assertTrue(md.length() > 1000);
		// every node is in the Markdown again
		Document back = parse(MarkdownConverter.toMapXml(md, "x"));
		Document original = parse(new String(java.nio.file.Files
				.readAllBytes(new File("doc/freemind.mm").toPath()), "UTF-8"));
		assertEquals(original.getElementsByTagName("node").getLength(), back
				.getElementsByTagName("node").getLength());
	}

	// ------------------------------------------------------------------

	private MindMapNode load(String mapXml) throws Exception {
		File f = File.createTempFile("md-test", ".mm", new File("bin"));
		f.deleteOnExit();
		try (Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8")) {
			w.write(mapXml);
		}
		return loadFile(f.getPath());
	}

	private MindMapNode loadFile(String path) throws Exception {
		mFreeMindMain.getProperties().setProperty(
				FreeMind.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		MapView view = new IndependantMapViewCreator().createMapViewForFile(
				path, parent, mFreeMindMain);
		return view.getModel().getRootNode();
	}

	private static Document parse(String xml) throws Exception {
		return DocumentBuilderFactory.newInstance().newDocumentBuilder()
				.parse(new ByteArrayInputStream(xml.getBytes("UTF-8")));
	}

	private static Element firstNode(Element map) {
		return (Element) map.getElementsByTagName("node").item(0);
	}

	private static Element child(Element node, int index) {
		NodeList list = node.getChildNodes();
		int n = 0;
		for (int i = 0; i < list.getLength(); i++) {
			if (list.item(i) instanceof Element
					&& "node".equals(list.item(i).getNodeName())) {
				if (n++ == index) {
					return (Element) list.item(i);
				}
			}
		}
		fail("no child " + index + " of " + node.getAttribute("TEXT"));
		return null;
	}

	private static int children(Element node) {
		NodeList list = node.getChildNodes();
		int n = 0;
		for (int i = 0; i < list.getLength(); i++) {
			if (list.item(i) instanceof Element
					&& "node".equals(list.item(i).getNodeName())) {
				n++;
			}
		}
		return n;
	}

	private static String noteOf(Element node) {
		NodeList list = node.getChildNodes();
		for (int i = 0; i < list.getLength(); i++) {
			if (list.item(i) instanceof Element
					&& "richcontent".equals(list.item(i).getNodeName())) {
				return list.item(i).getTextContent();
			}
		}
		return "";
	}

	/** All node texts with their depth, in document order. */
	private static String texts(Document map) {
		StringBuilder s = new StringBuilder();
		appendTexts(firstNode(map.getDocumentElement()), 0, s);
		return s.toString();
	}

	private static void appendTexts(Element node, int depth, StringBuilder s) {
		s.append(depth).append(':').append(node.getAttribute("TEXT"))
				.append('|').append(node.getAttribute("LINK")).append('\n');
		for (int i = 0; i < children(node); i++) {
			appendTexts(child(node, i), depth + 1, s);
		}
	}
}
