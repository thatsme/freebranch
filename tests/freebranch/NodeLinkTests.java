package tests.freebranch;

import java.io.File;
import java.nio.file.Files;

import junit.framework.TestCase;
import freebranch.main.Tools;
import freebranch.modes.mindmapmode.actions.SetLinkByTextFieldAction;

/**
 * Links entered with Insert > Hyperlink (Text Field): a pasted file link to
 * a map (and node) is stored relative to the map, as the file chooser does.
 */
public class NodeLinkTests extends TestCase {

	private File dir;
	private File budget;
	private File plan;
	private File sub;

	protected void setUp() throws Exception {
		dir = Files.createTempDirectory("nodelinks").toFile().getCanonicalFile();
		budget = new File(dir, "budget.mm");
		sub = new File(new File(dir, "projects"), "plan 2027.mm");
		plan = new File(dir, "plan.mm");
	}

	protected void tearDown() throws Exception {
		// only folders were created
		new File(dir, "projects").delete();
		dir.delete();
	}

	/** The absolute link to node pId of the map pFile. */
	private static String linkTo(File pFile, String pId) throws Exception {
		return Tools.fileToUrl(pFile) + "#" + pId;
	}

	public void testSameMapBecomesLocalLink() throws Exception {
		String link = linkTo(budget, "ID_1");
		assertEquals("#ID_1", SetLinkByTextFieldAction.relativeToMap(link, budget));
	}

	public void testOtherMapInSameFolder() throws Exception {
		String link = linkTo(budget, "ID_1");
		assertEquals("budget.mm#ID_1",
				SetLinkByTextFieldAction.relativeToMap(link, plan));
	}

	public void testOtherMapInSubfolderAndBack() throws Exception {
		String toSub = linkTo(sub, "ID_2");
		assertEquals("projects/plan%202027.mm#ID_2",
				SetLinkByTextFieldAction.relativeToMap(toSub, budget));
		String back = linkTo(budget, "ID_1");
		assertEquals("../budget.mm#ID_1",
				SetLinkByTextFieldAction.relativeToMap(back, sub));
	}

	public void testOtherLinksUnchanged() throws Exception {
		assertEquals("https://example.org/a#b", SetLinkByTextFieldAction
				.relativeToMap("https://example.org/a#b", budget));
		assertEquals("#ID_3",
				SetLinkByTextFieldAction.relativeToMap("#ID_3", budget));
		String link = linkTo(budget, "ID_1");
		assertEquals("unsaved map keeps the absolute link", link,
				SetLinkByTextFieldAction.relativeToMap(link, null));
	}
}
