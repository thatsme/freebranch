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
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

import junit.framework.TestCase;
import freebranch.modes.mindmapmode.AutosaveRecovery;
import freebranch.modes.mindmapmode.MindMapMapModel;

/** Finding automatic saves to offer after a crash. */
public class AutosaveRecoveryTests extends TestCase {

	private File mDir;

	protected void setUp() throws Exception {
		mDir = new File("bin/test-autosave-recovery");
		deleteTree(mDir);
		assertTrue(mDir.mkdirs());
	}

	protected void tearDown() throws Exception {
		deleteTree(mDir);
	}

	public void testNewestAutoSaveOfAMapIsOffered() throws Exception {
		File map = file("Plan.mm", 1000000L);
		File older = autoSave("FM_Plan.mm111.mm", 2000000L, map);
		File newer = autoSave("FM_Plan.mm222.mm", 3000000L, map);

		List found = AutosaveRecovery.findCandidates(mDir);
		assertEquals(1, found.size());
		AutosaveRecovery.Candidate c = (AutosaveRecovery.Candidate) found
				.get(0);
		assertEquals(map.getAbsoluteFile(), c.original.getAbsoluteFile());
		assertEquals(newer, c.newest);
		assertEquals(2, c.files.size());
		assertTrue(c.files.contains(older));
	}

	public void testMapSavedAfterTheAutoSaveIsNotOffered() throws Exception {
		File map = file("Done.mm", 5000000L);
		autoSave("FM_Done.mm333.mm", 4000000L, map);
		assertTrue(AutosaveRecovery.findCandidates(mDir).isEmpty());
	}

	public void testNeverSavedMapIsOffered() throws Exception {
		autoSave("FM_Map1444.mm", 4000000L, null);
		List found = AutosaveRecovery.findCandidates(mDir);
		assertEquals(1, found.size());
		assertNull(((AutosaveRecovery.Candidate) found.get(0)).original);
	}

	public void testAutoSaveWithoutOriginIsOfferedByName() throws Exception {
		// written by FreeMind 1.0, which did not record the map file
		file("FM_freebranch.mm14249171641502849290.mm", 4000000L);
		List found = AutosaveRecovery.findCandidates(mDir);
		assertEquals(1, found.size());
		assertEquals("freebranch.mm",
				((AutosaveRecovery.Candidate) found.get(0)).name);
	}

	public void testOtherFilesAreIgnored() throws Exception {
		file("auto.properties", 1000L);
		file("Notes.mm", 1000L);
		assertTrue(AutosaveRecovery.findCandidates(mDir).isEmpty());
	}

	public void testGuessName() {
		assertEquals("My map.mm",
				AutosaveRecovery.guessName("FM_My map.mm8237465238.mm"));
	}

	private File autoSave(String name, long time, File map) throws IOException {
		File f = file(name, time);
		MindMapMapModel.writeOrigin(f, map, false);
		return f;
	}

	private File file(String name, long time) throws IOException {
		File f = new File(mDir, name);
		FileOutputStream out = new FileOutputStream(f);
		out.write("<map version=\"1.0.1\"><node TEXT=\"x\"/></map>".getBytes());
		out.close();
		assertTrue(f.setLastModified(time));
		return f;
	}

	private static void deleteTree(File file) {
		File[] children = file.listFiles();
		if (children != null) {
			for (int i = 0; i < children.length; i++) {
				deleteTree(children[i]);
			}
		}
		file.delete();
	}
}
