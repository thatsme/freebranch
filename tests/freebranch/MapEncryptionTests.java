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

import junit.framework.TestCase;
import freebranch.main.MapEncryption;
import freebranch.main.Tools;

/** Encryption of encrypted nodes and maps. */
public class MapEncryptionTests extends TestCase {

	private static final String TEXT = "<map version=\"1.0.1\"><node TEXT=\"Sécret ✓\"/></map>";

	private static StringBuffer pw(String s) {
		return new StringBuffer(s);
	}

	public void testRoundTrip() {
		String encrypted = new MapEncryption(pw("correct horse")).encrypt(TEXT);
		assertTrue(encrypted, encrypted.startsWith("AES1:600000:"));
		assertEquals(TEXT, new MapEncryption(pw("correct horse"))
				.decrypt(encrypted));
	}

	public void testWrongPasswordGivesNull() {
		String encrypted = new MapEncryption(pw("right")).encrypt(TEXT);
		assertNull(new MapEncryption(pw("wrong")).decrypt(encrypted));
	}

	public void testAlteredContentIsDetected() {
		String encrypted = new MapEncryption(pw("pw")).encrypt(TEXT);
		int last = encrypted.length() - 3;
		char c = encrypted.charAt(last);
		String altered = encrypted.substring(0, last)
				+ (c == 'A' ? 'B' : 'A') + encrypted.substring(last + 1);
		assertNull(new MapEncryption(pw("pw")).decrypt(altered));
	}

	public void testEachEncryptionIsDifferent() {
		MapEncryption crypto = new MapEncryption(pw("pw"));
		String a = crypto.encrypt(TEXT);
		String b = crypto.encrypt(TEXT);
		assertFalse(a.equals(b));
		assertEquals(TEXT, crypto.decrypt(a));
		assertEquals(TEXT, crypto.decrypt(b));
	}

	public void testKeyIsReusedForRepeatedSaves() {
		MapEncryption crypto = new MapEncryption(pw("pw"));
		crypto.encrypt(TEXT); // derives the key (slow on purpose)
		long start = System.nanoTime();
		for (int i = 0; i < 20; i++) {
			crypto.encrypt(TEXT);
		}
		long ms = (System.nanoTime() - start) / 1000000;
		assertTrue("20 saves took " + ms + " ms", ms < 1000);
	}

	public void testFreeBranch10DesContentStillOpens() {
		// what FreeMind 1.0 wrote for encrypted nodes
		String legacy = new Tools.SingleDesEncrypter(pw("old")).encrypt(TEXT);
		assertFalse(MapEncryption.isCurrentFormat(legacy));
		assertEquals(TEXT, new MapEncryption(pw("old")).decrypt(legacy));
		assertNull(new MapEncryption(pw("bad")).decrypt(legacy));
	}

	public void testTripleDesContentStillOpens() {
		String legacy = new Tools.TripleDesEncrypter(pw("old3")).encrypt(TEXT);
		assertEquals(TEXT, new MapEncryption(pw("old3")).decrypt(legacy));
	}

	public void testHostileIterationCountIsRejected() {
		String encrypted = new MapEncryption(pw("pw")).encrypt(TEXT);
		String hostile = encrypted.replaceFirst("AES1:600000:",
				"AES1:2000000000:");
		long start = System.nanoTime();
		assertNull(new MapEncryption(pw("pw")).decrypt(hostile));
		assertTrue((System.nanoTime() - start) / 1000000 < 500);
	}

	public void testGarbageGivesNull() {
		assertNull(new MapEncryption(pw("pw")).decrypt("AES1:x:y:z"));
		assertNull(new MapEncryption(pw("pw")).decrypt("AES1:"));
	}
}
