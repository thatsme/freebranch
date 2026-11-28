/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2006  Christian Foltin <christianfoltin@users.sourceforge.net>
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
/*$Id: FindTextTests.java,v 1.1.2.8 2008/12/09 21:09:43 christianfoltin Exp $*/

package tests.freebranch.findreplace;

import java.util.ArrayList;
import java.util.regex.Pattern;

import tests.freebranch.FreeBranchTestBase;
import freebranch.controller.SearchPanel;
import freebranch.main.HtmlTools;

/** HTML-aware find and replace (Search panel). */
public class FindTextTests extends FreeBranchTestBase {

	public void testTagRemoval() throws Exception {
		String input = "<html>test</html>";
		assertEquals("tags are removed:", "test",
				HtmlTools.removeHtmlTagsFromString(input));
	}

	public void testTagRemovalWithNewlines() throws Exception {
		String input = "<html><strong\nref=\"test2\">test</strong></html\n>";
		assertEquals("tags are removed:", "test",
				HtmlTools.removeHtmlTagsFromString(input));
	}

	public void testTagRemovalOnlyForHtmlText() throws Exception {
		String input = "test<test>";
		assertEquals("nothing is removed:", input,
				HtmlTools.removeHtmlTagsFromString(input));
	}

	public void testPositions() throws Exception {
		HtmlTools.IndexPair pair1 = new HtmlTools.IndexPair(0, 6, 0, 0, false);
		HtmlTools.IndexPair pair2 = new HtmlTools.IndexPair(6, 14, 0, 0, false);
		HtmlTools.IndexPair pair3 = new HtmlTools.IndexPair(14, 27, 0, 4, false);
		HtmlTools.IndexPair pair4 = new HtmlTools.IndexPair(27, 34, 4, 4, false);
		HtmlTools.IndexPair pair5 = new HtmlTools.IndexPair(34, 34, 4, 4, false);
		ArrayList list = new ArrayList();
		list.add(pair1);
		list.add(pair2);
		list.add(pair3);
		list.add(pair4);
		list.add(pair5);
		assertEquals(0,
				HtmlTools.getInstance().getMinimalOriginalPosition(0, list));
		assertEquals(14,
				HtmlTools.getInstance().getMaximalOriginalPosition(0, list));
		assertEquals(18,
				HtmlTools.getInstance().getMinimalOriginalPosition(4, list));
		assertEquals(34,
				HtmlTools.getInstance().getMaximalOriginalPosition(4, list));
	}

	public void testDirectReplace() throws Exception {
		assertEquals(
				"<html><strong>blabla</strong></html>",
				HtmlTools.getInstance().getReplaceResult(
						Pattern.compile("test"), "blabla",
						"<html><strong>test</strong></html>"));
		assertEquals(
				"<html><strong>blabla und so weiter</strong></html>",
				HtmlTools.getInstance().getReplaceResult(
						Pattern.compile("test"), "blabla",
						"<html><strong>test und so weiter</strong></html>"));
		assertEquals(
				"<html><strong>blabla</strong></html>",
				HtmlTools.getInstance().getReplaceResult(
						Pattern.compile("strong"), "strang",
						"<html><strong>blabla</strong></html>"));
	}

	public void testReplaceNodeText() throws Exception {
		// normal text is replaced,
		check("<html><strong>test</strong></html>",
				"<html><strong>blabla</strong></html>", "test", "blabla");
		// but tags not:
		check("<html><strong>test</strong></html>",
				"<html><strong>test</strong></html>", "strong", "strang");
		// text split by a tag is not matched (left unchanged):
		check("<html><strong>tes</strong>t</html>",
				"<html><strong>tes</strong>t</html>", "test", "blabla");
		check("<html>tes<strong>t</strong></html>",
				"<html>tes<strong>t</strong></html>", "test", "blabla");
		// replace with text around it
		check("<html>before<strong>test</strong>after</html>",
				"<html>before<strong>blabla</strong>after</html>", "test",
				"blabla");
		// no replace at all
		check("<html><strong>tes</strong>t</html>",
				"<html><strong>tes</strong>t</html>", "text", "blabla");
		// no html at all
		check("beforetestafter", "beforeblablaafter", "test", "blabla");
	}

	public void testReplaceIgnoresCaseAndRegexCharacters() throws Exception {
		check("Backend and Frontend", "BackEND and FrontEND", "end", "END");
		check("cost (EUR) 5", "cost [EUR] 5", "(EUR)", "[EUR]");
		check("a.b a-b", "a$1b a-b", "a.b", "a$1b");
	}

	private void check(String input, String expected, String find,
			String replacement) {
		assertEquals(expected, SearchPanel.replace(input, find, replacement));
	}
}
