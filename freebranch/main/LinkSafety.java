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
package freebranch.main;

import java.net.URL;
import java.text.MessageFormat;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import javax.swing.JOptionPane;

/**
 * Links in maps can point to files, programs and other computers, and a map
 * may come from someone else (a download, a shared map). Before such a link
 * is followed the user sees where it goes:
 * <ul>
 * <li>web addresses (http, https) and mail links open directly, except in a
 * shared map, where every link is shown first;</li>
 * <li>a file or program on this computer, or any other kind of link, is
 * shown first; once confirmed it opens without asking again until FreeBranch
 * is closed (not in a shared map);</li>
 * <li>a file on another computer (\\server\share, file://server/..., smb:)
 * is always shown with a warning: opening it makes the operating system sign
 * in to that computer, which can hand it the user's Windows credentials.</li>
 * </ul>
 * Linked maps (.mm) on this computer open without asking: opening a map
 * runs nothing.
 */
public final class LinkSafety {

	public enum Kind {
		/** http, https, mailto */
		WEB,
		/** a file or folder on this computer */
		LOCAL_FILE,
		/** a file on another computer, or a network file protocol */
		NETWORK_FILE,
		/** any other scheme (it may start a program) */
		OTHER
	}

	private static final Set<String> NETWORK_SCHEMES = new HashSet<>(
			java.util.Arrays.asList("smb", "cifs", "nfs", "afp", "webdav",
					"dav", "ftp", "sftp", "ssh", "telnet"));

	/** Links confirmed in this session (outside shared maps). */
	private static final Set<String> CONFIRMED = Collections
			.synchronizedSet(new HashSet<>());

	private LinkSafety() {
	}

	/** What the link points to, judged on the resolved target. */
	public static Kind kindOf(URL url) {
		String scheme = url.getProtocol() == null ? "" : url.getProtocol()
				.toLowerCase(Locale.ROOT);
		if (scheme.equals("http") || scheme.equals("https")
				|| scheme.equals("mailto")) {
			return Kind.WEB;
		}
		if (NETWORK_SCHEMES.contains(scheme)) {
			return Kind.NETWORK_FILE;
		}
		if (scheme.equals("file")) {
			return isOtherComputer(url) ? Kind.NETWORK_FILE : Kind.LOCAL_FILE;
		}
		return Kind.OTHER;
	}

	/**
	 * A file URL that names a server: file://server/share/x, the UNC forms
	 * file:////server/share/x and file:\\server\share, or a path that
	 * resolves to \\server\... on Windows.
	 */
	static boolean isOtherComputer(URL url) {
		String host = url.getHost();
		if (host != null && !host.isEmpty()
				&& !host.equalsIgnoreCase("localhost")) {
			return true;
		}
		String path = url.getPath() == null ? "" : url.getPath();
		String slashes = path.replace('\\', '/');
		if (slashes.startsWith("//")) {
			return true;
		}
		try {
			String file = Tools.urlToFile(url).getPath();
			return file.startsWith("\\\\") || file.startsWith("//");
		} catch (Exception e) {
			// not a usable file URL: treat as remote, it is shown first
			return true;
		}
	}

	/** Whether the user must see the link before it is followed. */
	public static boolean needsConfirmation(URL url, boolean pSharedMap,
			boolean pIsMap) {
		Kind kind = kindOf(url);
		if (kind == Kind.NETWORK_FILE) {
			return true;
		}
		if (pSharedMap) {
			return true;
		}
		if (kind == Kind.WEB) {
			return false;
		}
		if (kind == Kind.LOCAL_FILE && pIsMap) {
			return false;
		}
		return !CONFIRMED.contains(url.toExternalForm());
	}

	/**
	 * Shows the link and asks whether to follow it, when needed (EDT).
	 * pSharedMap: the link is in a map shared on the network. pIsMap: the
	 * target is a map (.mm) that FreeBranch opens itself.
	 */
	public static boolean confirm(FreeBranchMain frame, URL url,
			boolean pSharedMap, boolean pIsMap) {
		if (!needsConfirmation(url, pSharedMap, pIsMap)) {
			return true;
		}
		Kind kind = kindOf(url);
		String key = kind == Kind.NETWORK_FILE ? "link_confirm_network"
				: pSharedMap ? "link_confirm_shared" : "link_confirm_local";
		String target = kind == Kind.LOCAL_FILE ? displayFile(url) : url
				.toExternalForm();
		String message = MessageFormat.format(frame.getResourceString(key),
				target);
		Object[] options = { frame.getResourceString("link_confirm_open"),
				frame.getResourceString("cancel").replace("&", "") };
		int answer = JOptionPane.showOptionDialog(frame.getJFrame(), message,
				frame.getResourceString("link_confirm_title"),
				JOptionPane.DEFAULT_OPTION,
				kind == Kind.NETWORK_FILE ? JOptionPane.WARNING_MESSAGE
						: JOptionPane.QUESTION_MESSAGE, null, options,
				options[1]);
		if (answer != 0) {
			return false;
		}
		if (!pSharedMap && kind != Kind.NETWORK_FILE) {
			CONFIRMED.add(url.toExternalForm());
		}
		return true;
	}

	private static String displayFile(URL url) {
		try {
			return Tools.urlToFile(url).getPath();
		} catch (Exception e) {
			return url.toExternalForm();
		}
	}
}
