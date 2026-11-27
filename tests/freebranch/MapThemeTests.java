package tests.freebranch;

import java.awt.Font;
import java.util.HashSet;
import java.util.Set;

import junit.framework.TestCase;
import freebranch.main.MapTheme;
import freebranch.modes.MindMapNode;

/** The themes of Format > Map Theme. */
public class MapThemeTests extends TestCase {

	public void testSixThemesWithUniqueIds() {
		assertEquals(6, MapTheme.all().size());
		Set<String> ids = new HashSet<>();
		for (MapTheme theme : MapTheme.all()) {
			assertTrue("unique " + theme.getId(), ids.add(theme.getId()));
			assertSame(theme, MapTheme.byId(theme.getId()));
		}
		assertNull(MapTheme.byId("no such theme"));
	}

	public void testOnlyClassicIsNotModern() {
		for (MapTheme theme : MapTheme.all()) {
			assertEquals(theme.getId(), theme != MapTheme.CLASSIC, theme.isModern());
		}
	}

	public void testBranchColorsCycle() {
		for (MapTheme theme : MapTheme.all()) {
			assertNotNull(theme.branchColor(0));
			assertNotNull(theme.branchColor(-3));
			// the palette repeats after its length (6 to 8 colors)
			boolean repeats = false;
			for (int n = 6; n <= 8; n++) {
				repeats |= theme.branchColor(0).equals(theme.branchColor(n))
						&& theme.branchColor(1).equals(theme.branchColor(n + 1));
			}
			assertTrue(theme.getId(), repeats);
		}
	}

	public void testShapesPerLevel() {
		assertEquals(MindMapNode.STYLE_BUBBLE, MapTheme.BOLD.nodeStyle(1));
		assertNull("Bold: deeper levels as usual", MapTheme.BOLD.nodeStyle(2));
		assertEquals(MindMapNode.STYLE_BUBBLE, MapTheme.PASTEL.nodeStyle(3));
		assertNull(MapTheme.MODERN.nodeStyle(1));
		assertEquals("horizontal", MapTheme.BLUEPRINT.edgeStyle());
		assertNull(MapTheme.MODERN.edgeStyle());
	}

	public void testFontsPerLevel() {
		Font base = new Font("SansSerif", Font.PLAIN, 12);
		Font root = MapTheme.NOTEBOOK.font(0, base);
		assertEquals("Serif", root.getFamily());
		assertTrue(root.isBold());
		assertEquals(26, root.getSize());
		assertEquals(18, MapTheme.NOTEBOOK.font(1, base).getSize());
		assertSame("deeper levels keep the default font", base,
				MapTheme.NOTEBOOK.font(2, base));
		assertSame(base, MapTheme.MODERN.font(0, base));
	}

	public void testEdgeWidthsGetThinner() {
		for (MapTheme theme : MapTheme.all()) {
			assertTrue(theme.edgeWidth(1) >= theme.edgeWidth(2));
			assertTrue(theme.edgeWidth(2) >= theme.edgeWidth(3));
		}
	}
}
