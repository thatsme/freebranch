package tests.freebranch;

import java.io.File;
import java.nio.file.Files;

import junit.framework.TestCase;
import freebranch.main.Tools;
import freebranch.modes.mindmapmode.actions.CopyNodeLinkAction;
import freebranch.modes.mindmapmode.actions.SetLinkByTextFieldAction;

/** Edit > Copy Link to Node and pasting the link with Hyperlink (Text Field). */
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

	public void testLinkOfUnsavedMapIsLocal() {
		assertEquals("#ID_1", CopyNodeLinkAction.linkTo(null, "ID_1"));
	}

	public void testLinkOfSavedMap() throws Exception {
		assertEquals(Tools.fileToUrl(budget) + "#ID_1",
				CopyNodeLinkAction.linkTo(budget, "ID_1"));
	}

	public void testSameMapBecomesLocalLink() {
		String link = CopyNodeLinkAction.linkTo(budget, "ID_1");
		assertEquals("#ID_1", SetLinkByTextFieldAction.relativeToMap(link, budget));
	}

	public void testOtherMapInSameFolder() {
		String link = CopyNodeLinkAction.linkTo(budget, "ID_1");
		assertEquals("budget.mm#ID_1",
				SetLinkByTextFieldAction.relativeToMap(link, plan));
	}

	public void testOtherMapInSubfolderAndBack() {
		String toSub = CopyNodeLinkAction.linkTo(sub, "ID_2");
		assertEquals("projects/plan%202027.mm#ID_2",
				SetLinkByTextFieldAction.relativeToMap(toSub, budget));
		String back = CopyNodeLinkAction.linkTo(budget, "ID_1");
		assertEquals("../budget.mm#ID_1",
				SetLinkByTextFieldAction.relativeToMap(back, sub));
	}

	public void testOtherLinksUnchanged() {
		assertEquals("https://example.org/a#b", SetLinkByTextFieldAction
				.relativeToMap("https://example.org/a#b", budget));
		assertEquals("#ID_3",
				SetLinkByTextFieldAction.relativeToMap("#ID_3", budget));
		String link = CopyNodeLinkAction.linkTo(budget, "ID_1");
		assertEquals("unsaved map keeps the absolute link", link,
				SetLinkByTextFieldAction.relativeToMap(link, null));
	}
}
