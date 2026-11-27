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
import java.io.File;
import java.nio.file.Files;
import java.util.ListIterator;

import javax.swing.JPanel;

import freebranch.main.FreeBranch;
import freebranch.modes.MindMapNode;
import freebranch.view.mindmapview.IndependantMapViewCreator;
import freebranch.view.mindmapview.MapView;

/** The help maps (Help > Documentation) open, and no longer point to FreeBranch's web sites. */
public class HelpMapTests extends FreeBranchTestBase {

	private static final String[] FORMER_SITES = { "freemind.sourceforge.net",
			"sourceforge.net/project", "cvs.sourceforge.net", "sourceforge.jp",
			"java.sun.com" };

	public void testEveryHelpMapOpensWithoutFormerWebLinks() throws Exception {
		File[] maps = new File("doc").listFiles((dir, name) -> name
				.matches("freebranch(_\\w+)?\\.mm"));
		assertNotNull(maps);
		assertTrue(maps.length >= 10);
		for (File map : maps) {
			String raw = new String(Files.readAllBytes(map.toPath()), "ISO-8859-1");
			for (String site : FORMER_SITES) {
				assertTrue(map + " still links to " + site, raw.indexOf(site) < 0);
			}
			MapView view = open(map);
			assertTrue(map + " is empty", count(view.getModel().getRootNode()) > 100);
		}
	}

	/** Help > Examples: every map opens and every connector finds its node. */
	public void testEveryExampleMapOpensWithItsConnectors() throws Exception {
		File[] maps = new File("doc/examples").listFiles((dir, name) -> name
				.endsWith(".mm"));
		assertNotNull(maps);
		assertTrue("example maps", maps.length >= 4);
		for (File map : maps) {
			String raw = new String(Files.readAllBytes(map.toPath()), "UTF-8");
			int connectors = raw.split("<arrowlink ", -1).length - 1;
			MapView view = open(map);
			MindMapNode root = view.getModel().getRootNode();
			assertTrue(map + " is almost empty", count(root) > 10);
			assertEquals(map + ": connectors whose node was found", connectors,
					countLinks(view, root));
		}
	}

	/** File > New from Template: every template opens, with preview and description. */
	public void testEveryTemplateOpensWithPreviewAndTheme() throws Exception {
		java.util.List<freebranch.modes.mindmapmode.Templates.Template> templates = freebranch.modes.mindmapmode.Templates
				.list(new File("doc/templates"), true);
		assertTrue("templates", templates.size() >= 9);
		for (freebranch.modes.mindmapmode.Templates.Template t : templates) {
			assertNotNull(t.title + ": preview", t.preview);
			assertFalse(t.title + ": description", t.description.isEmpty());
			MapView view = open(t.map);
			String theme = freebranch.modes.attributes.MapSettings.get(view
					.getModel(), freebranch.main.MapTheme.SETTING);
			assertNotNull(t.title + ": theme " + theme,
					freebranch.main.MapTheme.byId(theme));
		}
	}

	public void testTemplateNamesAreSafeFileNames() {
		assertEquals("Plan- Q1-Q2", freebranch.modes.mindmapmode.Templates
				.safeName(" Plan: Q1/Q2 "));
		assertEquals("Template", freebranch.modes.mindmapmode.Templates
				.safeName("   "));
	}

	private static int countLinks(MapView view, MindMapNode node) {
		int n = view.getModel().getLinkRegistry().getAllLinksFromMe(node).size();
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			n += countLinks(view, (MindMapNode) it.next());
		}
		return n;
	}

	public void testEncryptionChapterInEnglishAndItalian() throws Exception {
		assertChapter("doc/freebranch.mm", "Encryption and sharing");
		assertChapter("doc/freebranch_it.mm", "Cifratura e condivisione");
	}

	private void assertChapter(String file, String title) throws Exception {
		MindMapNode root = open(new File(file)).getModel().getRootNode();
		for (ListIterator it = root.childrenUnfolded(); it.hasNext();) {
			MindMapNode chapter = (MindMapNode) it.next();
			if (title.equals(chapter.getText())) {
				assertTrue(count(chapter) > 40);
				return;
			}
		}
		fail(file + " lacks the chapter " + title);
	}

	private static int count(MindMapNode node) {
		int n = 1;
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			n += count((MindMapNode) it.next());
		}
		return n;
	}

	private MapView open(File file) throws Exception {
		mFreeBranchMain.getProperties().setProperty(
				FreeBranch.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		return new IndependantMapViewCreator().createMapViewForFile(
				file.getPath(), parent, mFreeBranchMain);
	}
}
