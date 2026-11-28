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

import groovy.lang.Binding;
import groovy.lang.GroovyShell;

import java.util.Arrays;

import junit.framework.TestCase;
import plugins.script.ScriptGuard;
import plugins.script.ScriptTrust;

/** The compile-time guard for restricted scripts, and trust fingerprints. */
public class ScriptGuardTests extends TestCase {

	/** Runs the script with all restrictions on. */
	private static Object run(String script) {
		return run(script, false, false, false);
	}

	private static Object run(String script, boolean files, boolean network,
			boolean exec) {
		Binding binding = new Binding();
		binding.setVariable("x", Integer.valueOf(2));
		GroovyShell shell = ScriptGuard.unrestricted(files, network, exec) ? new GroovyShell(
				binding) : new GroovyShell(binding, ScriptGuard.configuration(
				script, files, network, exec));
		return shell.parse(script).run();
	}

	private static void assertRefused(String script) {
		try {
			run(script);
			fail("not refused: " + script);
		} catch (SecurityException expected) {
		} catch (org.codehaus.groovy.control.CompilationFailedException expected) {
		}
	}

	public void testOrdinaryScriptsStillWork() {
		assertEquals(Integer.valueOf(6), run("x * 3"));
		assertEquals("AB", run("'ab'.toUpperCase()"));
		assertEquals("a-b", run("def sb = new StringBuilder(); sb.append('a').append('-b'); sb.toString()"));
		assertEquals(Integer.valueOf(6), run("[1, 2, 3].sum()"));
		assertEquals(Arrays.asList(new Integer[] { 2, 4 }),
				run("[1, 2].collect { it * x }"));
		assertEquals("v", run("def m = [k: 'v']; m.k"));
		assertEquals(Integer.valueOf(3), run("Math.max(3, x)"));
		run("println 'output is fine'");
		run("def d = new Date(); d.time > 0");
	}

	public void testFilesAreRefused() {
		assertRefused("new File('x.txt').text");
		assertRefused("new java.io.File('x').delete()");
		assertRefused("import java.nio.file.Files\nFiles.readAllBytes(null)");
		assertRefused("java.nio.file.Paths.get('a')");
		assertRefused("File f = null; f");
		assertRefused("def g = null; (File) g");
		assertRefused("def g = null; g as File");
		assertRefused("new FileWriter('out.txt')");
	}

	public void testNetworkIsRefused() {
		assertRefused("new URL('http://example.org').text");
		assertRefused("'http://example.org'.toURL()");
		assertRefused("new Socket('example.org', 80)");
	}

	public void testProgramsAreRefused() {
		assertRefused("'calc'.execute()");
		assertRefused("['cmd', '/c', 'dir'].execute()");
		assertRefused("Runtime.getRuntime().exec('calc')");
		assertRefused("new ProcessBuilder('calc').start()");
	}

	public void testWaysAroundTheGuardAreRefused() {
		assertRefused("Class.forName('java.io.File')");
		assertRefused("'x'.class.forName('java.io.File')");
		assertRefused("'x'.getClass().getClassLoader()");
		assertRefused("String.metaClass.foo = { 1 }");
		assertRefused("new GroovyShell().evaluate('1')");
		assertRefused("Eval.me('1')");
		assertRefused("System.exit(0)");
		assertRefused("def m = 'execute'; 'calc'.\"$m\"()");
		assertRefused("@groovy.transform.ASTTest(value = { new File('x').delete() })\ndef a = 1");
		assertRefused("@Grab('org.foo:bar:1.0')\nimport foo.Bar");
	}

	public void testGrantedPermissionsLiftTheirPart() {
		// files allowed, network and programs still refused
		run("new File('.').exists()", true, false, false);
		try {
			run("'calc'.execute()", true, false, false);
			fail("execute must still be refused");
		} catch (org.codehaus.groovy.control.CompilationFailedException expected) {
		}
		// everything allowed: no guard at all
		assertNotNull(run("new File('.').getAbsolutePath()", true, true, true));
	}

	public void testFingerprintIdentifiesTheExactScript() {
		String a = ScriptTrust.fingerprint("node.text = 'a'");
		assertEquals(64, a.length());
		assertEquals(a, ScriptTrust.fingerprint("node.text = 'a'"));
		assertFalse(a.equals(ScriptTrust.fingerprint("node.text = 'b'")));
	}

	public void testOnlyUnknownScriptsNeedConfirmation() {
		FreeBranchMainMock frame = new FreeBranchMainMock();
		frame.getProperties().setProperty(ScriptTrust.PROPERTY,
				ScriptTrust.fingerprint("known()"));
		assertTrue(ScriptTrust.isTrusted(frame, "known()"));
		assertEquals(Arrays.asList(new String[] { "new()" }), ScriptTrust
				.untrusted(frame, Arrays.asList(new String[] { "known()",
						"new()" })));
	}
}
