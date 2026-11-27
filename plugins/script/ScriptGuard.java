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

package plugins.script;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import org.codehaus.groovy.ast.ClassNode;
import org.codehaus.groovy.ast.expr.CastExpression;
import org.codehaus.groovy.ast.expr.ClassExpression;
import org.codehaus.groovy.ast.expr.ConstructorCallExpression;
import org.codehaus.groovy.ast.expr.DeclarationExpression;
import org.codehaus.groovy.ast.expr.Expression;
import org.codehaus.groovy.ast.expr.MethodCallExpression;
import org.codehaus.groovy.ast.expr.PropertyExpression;
import org.codehaus.groovy.ast.expr.StaticMethodCallExpression;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.customizers.ImportCustomizer;
import org.codehaus.groovy.control.customizers.SecureASTCustomizer;

/**
 * Compile-time guard for scripts while file, network or program
 * restrictions are on (Java no longer offers a runtime sandbox for code in
 * the same process).
 * <p>
 * Refuses, before the script runs: use of classes for files, network,
 * processes, reflection and class loading (constructors, static calls,
 * imports, fully qualified names, typed variables), Groovy's "execute()"
 * and reflection-style calls (forName, getClassLoader, invokeMethod,
 * metaClass, ...), System.exit and similar, and compile-time code
 * (@ASTTest, @Grab).
 * <p>
 * This is a guard rail, not a wall: a value of such a class obtained from
 * FreeMind's own API and kept in an untyped ("def") variable cannot be
 * recognized before running. Whether to run a map's scripts at all is
 * decided by the trust prompt (see ScriptTrust).
 */
public final class ScriptGuard {

	/** Thrown when a script uses something the restrictions forbid. */
	public static class Refused extends SecurityException {
		public Refused(String message) {
			super(message);
		}
	}

	/** Code that runs during compilation, before any check can stop it. */
	private static final Pattern COMPILE_TIME_CODE = Pattern
			.compile("@\\s*(groovy\\.transform\\.)?(ASTTest|Grab\\w*)\\b"
					+ "|\\bgroovy\\.grape\\b|\\bGrape\\s*\\.");

	private static final String[] ALWAYS = { "java.lang.reflect.",
			"java.lang.invoke.", "java.lang.ClassLoader",
			"java.lang.Thread", "java.lang.ThreadGroup",
			"java.lang.Runtime", "java.lang.ProcessBuilder",
			"java.lang.Process", "java.lang.ProcessHandle",
			"java.lang.Module", "java.lang.ModuleLayer",
			"java.lang.instrument.", "java.security.",
			"java.util.ServiceLoader", "java.util.prefs.",
			"javax.script.", "javax.management.", "sun.", "jdk.",
			"groovy.lang.GroovyShell", "groovy.lang.GroovyClassLoader",
			"groovy.lang.MetaClass", "groovy.lang.ExpandoMetaClass",
			"groovy.util.Eval", "groovy.util.GroovyScriptEngine",
			"groovy.grape.", "org.codehaus.groovy.", "org.apache.groovy.",
			"freebranch.main.Tools", "freebranch.main.Resources" };

	private static final String[] FILES = { "java.io.File",
			"java.io.FileInputStream", "java.io.FileOutputStream",
			"java.io.FileReader", "java.io.FileWriter",
			"java.io.RandomAccessFile", "java.io.PrintWriter",
			"java.io.PrintStream", "java.nio.file.", "java.nio.channels.",
			"java.util.zip.", "java.util.jar." };

	private static final String[] NETWORK = { "java.net.", "javax.net.",
			"java.rmi.", "javax.naming.", "javax.mail." };

	/** Method names that open the way around the checks. */
	private static final Set ALWAYS_METHODS = new HashSet(Arrays
			.asList(new String[] { "forName", "getClassLoader", "loadClass",
					"defineClass", "newInstance", "getDeclaredMethod",
					"getDeclaredMethods", "getDeclaredField",
					"getDeclaredFields", "getDeclaredConstructor",
					"getMethod", "getMethods", "getField", "getConstructor",
					"invokeMethod", "getMetaClass", "setMetaClass",
					"getProperty", "setProperty", "evaluate", "parse",
					"exit", "halt", "setSecurityManager", "load",
					"loadLibrary", "setOut", "setErr", "setIn" }));

	private static final Set EXEC_METHODS = new HashSet(
			Arrays.asList(new String[] { "execute", "exec" }));

	private static final Set FILE_METHODS = new HashSet(Arrays
			.asList(new String[] { "newOutputStream", "newWriter",
					"newPrintWriter", "withWriter", "withOutputStream",
					"withPrintWriter", "setBytes", "deleteDir",
					"renameTo", "mkdir", "mkdirs", "createNewFile",
					"eachFile", "eachFileRecurse", "listFiles",
					"traverse" }));

	private static final Set NETWORK_METHODS = new HashSet(Arrays
			.asList(new String[] { "toURL", "toURI", "openConnection",
					"openStream" }));

	/** Property names that give access to classes and meta classes. */
	private static final Set ALWAYS_PROPERTIES = new HashSet(Arrays
			.asList(new String[] { "class", "metaClass", "classLoader",
					"declaredMethods", "declaredFields" }));

	private ScriptGuard() {
	}

	/**
	 * @return true if nothing is restricted (no guard needed).
	 */
	public static boolean unrestricted(boolean files, boolean network,
			boolean exec) {
		return files && network && exec;
	}

	/**
	 * Configuration for compiling a script under the given permissions.
	 *
	 * @throws Refused
	 *             if the script contains compile-time code.
	 */
	public static CompilerConfiguration configuration(String script,
			boolean files, boolean network, boolean exec) {
		if (COMPILE_TIME_CODE.matcher(script).find()) {
			throw new Refused("Compile-time code (@ASTTest, @Grab) is not "
					+ "allowed while scripts are restricted.");
		}
		final Set blocked = new HashSet(Arrays.asList(ALWAYS));
		final Set methods = new HashSet(ALWAYS_METHODS);
		final Set properties = new HashSet(ALWAYS_PROPERTIES);
		if (!files) {
			blocked.addAll(Arrays.asList(FILES));
			methods.addAll(FILE_METHODS);
		}
		if (!network) {
			blocked.addAll(Arrays.asList(NETWORK));
			methods.addAll(NETWORK_METHODS);
		}
		if (!exec) {
			methods.addAll(EXEC_METHODS);
		}
		SecureASTCustomizer secure = new SecureASTCustomizer();
		secure.setIndirectImportCheckEnabled(true);
		secure.addExpressionCheckers(new SecureASTCustomizer.ExpressionChecker() {
			public boolean isAuthorized(Expression e) {
				if (e instanceof ConstructorCallExpression
						|| e instanceof CastExpression) {
					return !isBlocked(e.getType(), blocked);
				}
				if (e instanceof DeclarationExpression) {
					Expression left = ((DeclarationExpression) e)
							.getLeftExpression();
					return !isBlocked(left.getType(), blocked);
				}
				if (e instanceof ClassExpression) {
					return !isBlocked(e.getType(), blocked);
				}
				if (e instanceof StaticMethodCallExpression) {
					StaticMethodCallExpression call = (StaticMethodCallExpression) e;
					return !isBlocked(call.getOwnerType(), blocked)
							&& !methods.contains(call.getMethod());
				}
				if (e instanceof MethodCallExpression) {
					MethodCallExpression call = (MethodCallExpression) e;
					String name = call.getMethodAsString();
					if (name == null) {
						return false; // dynamic name: "$x"() could be anything
					}
					return !methods.contains(name)
							&& !isBlocked(call.getObjectExpression().getType(),
									blocked);
				}
				if (e instanceof PropertyExpression) {
					PropertyExpression p = (PropertyExpression) e;
					String name = p.getPropertyAsString();
					if (name == null) {
						return false;
					}
					return !properties.contains(name)
							&& !isBlocked(p.getObjectExpression().getType(),
									blocked);
				}
				return true;
			}
		});
		CompilerConfiguration config = new CompilerConfiguration();
		config.addCompilationCustomizers(new ImportCustomizer(), secure);
		return config;
	}

	private static boolean isBlocked(ClassNode type, Set blocked) {
		if (type == null) {
			return false;
		}
		// arrays of blocked classes too
		while (type.isArray()) {
			type = type.getComponentType();
		}
		String name = type.getName();
		for (java.util.Iterator it = blocked.iterator(); it.hasNext();) {
			String b = (String) it.next();
			if (b.endsWith(".") ? name.startsWith(b) : name.equals(b)
					|| name.startsWith(b + "$")) {
				return true;
			}
		}
		return false;
	}
}
