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

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import freebranch.main.FreeBranchMain;

/**
 * Decides whether scripts may run, like macros in office programs: scripts
 * of a map are shown before they run the first time; "always trust"
 * remembers a SHA-256 fingerprint of each script, so a changed script is
 * shown again.
 */
public final class ScriptTrust {

	/** Fingerprints of trusted scripts, comma separated. */
	public static final String PROPERTY = "trusted_script_hashes";
	private static final int MAX_REMEMBERED = 500;

	public static final int CANCEL = 0;
	public static final int RUN_ONCE = 1;
	public static final int ALWAYS = 2;

	private ScriptTrust() {
	}

	public static String fingerprint(String script) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(
					script.getBytes(StandardCharsets.UTF_8));
			StringBuilder hex = new StringBuilder();
			for (int i = 0; i < digest.length; i++) {
				hex.append(String.format("%02x", digest[i] & 0xff));
			}
			return hex.toString();
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Set remembered(FreeBranchMain frame) {
		String value = frame.getProperty(PROPERTY);
		Set set = new LinkedHashSet();
		if (value != null && value.trim().length() > 0) {
			set.addAll(Arrays.asList(value.trim().split("\\s*,\\s*")));
		}
		return set;
	}

	public static boolean isTrusted(FreeBranchMain frame, String script) {
		return remembered(frame).contains(fingerprint(script));
	}

	/** The scripts not trusted yet, in their order. */
	public static List untrusted(FreeBranchMain frame, Collection scripts) {
		Set known = remembered(frame);
		List result = new ArrayList();
		for (Iterator it = scripts.iterator(); it.hasNext();) {
			String script = (String) it.next();
			if (!known.contains(fingerprint(script))) {
				result.add(script);
			}
		}
		return result;
	}

	public static void trust(FreeBranchMain frame, Collection scripts) {
		Set known = remembered(frame);
		for (Iterator it = scripts.iterator(); it.hasNext();) {
			String fp = fingerprint((String) it.next());
			known.remove(fp);
			known.add(fp); // most recent last
		}
		List list = new ArrayList(known);
		if (list.size() > MAX_REMEMBERED) {
			list = list.subList(list.size() - MAX_REMEMBERED, list.size());
		}
		StringBuilder value = new StringBuilder();
		for (int i = 0; i < list.size(); i++) {
			if (i > 0) {
				value.append(',');
			}
			value.append(list.get(i));
		}
		frame.setProperty(PROPERTY, value.toString());
	}

	/**
	 * Shows the scripts and asks whether to run them.
	 *
	 * @return CANCEL, RUN_ONCE or ALWAYS.
	 */
	public static int ask(FreeBranchMain frame, String mapName, List scripts) {
		final int[] result = { CANCEL };
		final JDialog dialog = new JDialog(frame.getJFrame(),
				frame.getResourceString("script_trust_title"), true);
		JPanel content = new JPanel(new BorderLayout(0, 10));
		content.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
		content.add(new JLabel("<html><body style='width:420px'>"
				+ escape(frame.getResourceString("script_trust_message")
						.replace("{0}", mapName == null ? "" : mapName)
						.replace("{1}", String.valueOf(scripts.size())))
				+ "</body></html>"), BorderLayout.NORTH);

		StringBuilder text = new StringBuilder();
		for (int i = 0; i < scripts.size(); i++) {
			if (scripts.size() > 1) {
				text.append("// ---- ").append(i + 1).append(" / ")
						.append(scripts.size()).append(" ----\n");
			}
			text.append(scripts.get(i)).append("\n\n");
		}
		JTextArea area = new JTextArea(text.toString().trim());
		area.setEditable(false);
		area.setFont(new Font(Font.MONOSPACED, Font.PLAIN,
				area.getFont().getSize()));
		area.setCaretPosition(0);
		JScrollPane scroll = new JScrollPane(area);
		scroll.setPreferredSize(new Dimension(620, 300));
		content.add(scroll, BorderLayout.CENTER);

		JButton cancel = new JButton(frame.getResourceString("script_trust_cancel"));
		JButton once = new JButton(frame.getResourceString("script_trust_once"));
		JButton always = new JButton(frame.getResourceString("script_trust_always"));
		cancel.addActionListener(e -> {
			result[0] = CANCEL;
			dialog.dispose();
		});
		once.addActionListener(e -> {
			result[0] = RUN_ONCE;
			dialog.dispose();
		});
		always.addActionListener(e -> {
			result[0] = ALWAYS;
			dialog.dispose();
		});
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		buttons.add(cancel);
		buttons.add(once);
		buttons.add(always);
		content.add(buttons, BorderLayout.SOUTH);

		dialog.setContentPane(content);
		// safe default: Enter cancels
		dialog.getRootPane().setDefaultButton(cancel);
		// Escape cancels too (the result stays CANCEL)
		freebranch.main.Tools.addEscapeActionToDialog(dialog);
		dialog.pack();
		dialog.setLocationRelativeTo(frame.getJFrame());
		dialog.setVisible(true);
		return result[0];
	}

	private static String escape(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;");
	}
}
