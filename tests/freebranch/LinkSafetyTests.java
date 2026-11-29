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

import java.io.File;
import java.net.URL;

import junit.framework.TestCase;
import freebranch.main.LinkSafety;
import freebranch.main.LinkSafety.Kind;
import freebranch.main.Tools;

/** Which links are shown before they are followed. */
public class LinkSafetyTests extends TestCase {

	private static Kind kind(String url) throws Exception {
		return LinkSafety.kindOf(new URL(url));
	}

	public void testWebLinksOpenDirectly() throws Exception {
		assertEquals(Kind.WEB, kind("https://example.org/a"));
		assertEquals(Kind.WEB, kind("http://example.org/a"));
		assertEquals(Kind.WEB, kind("mailto:someone@example.org"));
		assertFalse(LinkSafety.needsConfirmation(new URL("https://example.org/"),
				false, false));
	}

	public void testWebLinksInSharedMapsAreShown() throws Exception {
		assertTrue(LinkSafety.needsConfirmation(new URL("https://example.org/"),
				true, false));
	}

	public void testOtherComputersAreRecognised() throws Exception {
		assertEquals(Kind.NETWORK_FILE, kind("file://server/share/x.exe"));
		assertEquals(Kind.NETWORK_FILE, kind("file:////server/share/x.exe"));
		assertEquals(Kind.NETWORK_FILE, kind("ftp://server/x"));
		// schemes Java does not know (smb:, ms-...:) never reach the system
		try {
			new URL("smb://server/share/x");
			fail("smb: links would need a check of their own");
		} catch (java.net.MalformedURLException expected) {
		}
		// a Windows UNC path written without a scheme, as links often are
		URL unc = Tools.fileToUrl(new File("\\\\server\\share\\x.lnk"));
		if (File.separatorChar == '\\') {
			assertEquals(unc.toString(), Kind.NETWORK_FILE, LinkSafety
					.kindOf(unc));
		}
		// always shown, also for maps
		assertTrue(LinkSafety.needsConfirmation(new URL(
				"file://server/share/other.mm"), false, true));
	}

	public void testLocalFilesAreShownOnce() throws Exception {
		URL local = Tools.fileToUrl(new File(System.getProperty("java.io.tmpdir"),
				"tool.exe"));
		assertEquals(Kind.LOCAL_FILE, LinkSafety.kindOf(local));
		assertTrue(LinkSafety.needsConfirmation(local, false, false));
		URL map = Tools.fileToUrl(new File(System.getProperty("java.io.tmpdir"),
				"other.mm"));
		assertFalse(LinkSafety.needsConfirmation(map, false, true));
		assertTrue(LinkSafety.needsConfirmation(map, true, true));
	}

	public void testOtherSchemesAreShown() throws Exception {
		assertEquals(Kind.OTHER, kind("jar:file:/x.jar!/a"));
		assertTrue(LinkSafety.needsConfirmation(new URL("jar:file:/x.jar!/a"),
				false, false));
	}
}
