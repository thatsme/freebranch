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

package freebranch.modes.mindmapmode;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;

import freebranch.controller.Controller;
import freebranch.main.FreeBranchCommon;
import freebranch.main.FreeBranchMain;
import freebranch.main.Resources;
import freebranch.modes.MindMap;
import freebranch.modes.ModeController;

/**
 * Offers, at startup, to restore maps from automatic saves that a previous
 * session left behind (FreeBranch deletes them on a normal exit, so leftovers
 * mean it crashed or was killed). For each map only the newest automatic
 * save counts, and only if it is newer than the map file itself.
 */
public final class AutosaveRecovery {

	/** Automatic saves older than this are deleted when not needed. */
	private static final long STALE_AGE = 7L * 24 * 60 * 60 * 1000;

	/** The automatic saves of one map. */
	public static final class Candidate {
		/** Original map file, or null for a map that was never saved. */
		public final File original;
		/** Name to show. */
		public final String name;
		public final List files = new ArrayList();
		public File newest;

		Candidate(File original, String name) {
			this.original = original;
			this.name = name;
		}
	}

	private AutosaveRecovery() {
	}

	/** Called once the main window is shown. */
	public static void offer(FreeBranchMain frame) {
		File dir = MindMapMapModel.automaticSaveDirectory(frame);
		if (dir == null) {
			return;
		}
		List candidates = findCandidates(dir);
		if (candidates.isEmpty()) {
			return;
		}
		showDialog(frame, candidates);
	}

	/** Groups leftover automatic saves by map; drops outdated ones. */
	public static List findCandidates(File dir) {
		File[] files = dir.listFiles();
		if (files == null) {
			return Collections.EMPTY_LIST;
		}
		Map byMap = new LinkedHashMap();
		for (int i = 0; i < files.length; i++) {
			File f = files[i];
			String fileName = f.getName();
			if (!f.isFile() || !fileName.startsWith("FM_")
					|| !fileName.endsWith(FreeBranchCommon.FREEBRANCH_FILE_EXTENSION)) {
				continue;
			}
			File original = readOrigin(f);
			String key;
			String name;
			if (original != null) {
				key = original.getAbsolutePath();
				name = original.getName();
			} else {
				// older automatic saves have no origin file; name only
				name = guessName(fileName);
				key = "?" + name;
			}
			Candidate c = (Candidate) byMap.get(key);
			if (c == null) {
				c = new Candidate(original, name);
				byMap.put(key, c);
			}
			c.files.add(f);
			if (c.newest == null || f.lastModified() > c.newest.lastModified()) {
				c.newest = f;
			}
		}
		List result = new ArrayList();
		long now = System.currentTimeMillis();
		for (java.util.Iterator it = byMap.values().iterator(); it.hasNext();) {
			Candidate c = (Candidate) it.next();
			boolean savedAfterwards = c.original != null
					&& c.original.isFile()
					&& c.original.lastModified() >= c.newest.lastModified();
			if (savedAfterwards) {
				if (now - c.newest.lastModified() > STALE_AGE) {
					delete(c);
				}
				continue;
			}
			result.add(c);
		}
		return result;
	}

	/** The map file written next to an automatic save, or null. */
	public static File readOrigin(File autoSave) {
		File origin = new File(autoSave.getPath()
				+ MindMapMapModel.ORIGIN_SUFFIX);
		if (!origin.isFile()) {
			return null;
		}
		try {
			String path = new String(Files.readAllBytes(origin.toPath()),
					StandardCharsets.UTF_8).trim();
			return path.length() == 0 ? null : new File(path);
		} catch (IOException e) {
			return null;
		}
	}

	/** "FM_My map.mm12345.mm" becomes "My map.mm". */
	public static String guessName(String fileName) {
		String ext = FreeBranchCommon.FREEBRANCH_FILE_EXTENSION;
		String name = fileName.substring(3, fileName.length() - ext.length());
		name = name.replaceAll("\\d+$", "");
		return name.length() == 0 ? fileName : name;
	}

	static void delete(Candidate c) {
		for (int i = 0; i < c.files.size(); i++) {
			File f = (File) c.files.get(i);
			f.delete();
			new File(f.getPath() + MindMapMapModel.ORIGIN_SUFFIX).delete();
		}
	}

	private static void showDialog(final FreeBranchMain frame, final List candidates) {
		final JDialog dialog = new JDialog(frame.getJFrame(),
				frame.getResourceString("recovery_title"), true);
		JPanel content = new JPanel(new BorderLayout(0, 12));
		content.setBorder(BorderFactory.createEmptyBorder(16, 18, 12, 18));
		content.add(new JLabel(frame.getResourceString("recovery_message")),
				BorderLayout.NORTH);

		JPanel list = new JPanel();
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		final List boxes = new ArrayList();
		DateFormat time = DateFormat.getDateTimeInstance(DateFormat.MEDIUM,
				DateFormat.SHORT);
		for (int i = 0; i < candidates.size(); i++) {
			Candidate c = (Candidate) candidates.get(i);
			String where = c.original != null ? c.original.getParent() : frame
					.getResourceString("recovery_never_saved");
			JCheckBox box = new JCheckBox("<html><b>" + escape(c.name)
					+ "</b> &nbsp;" + escape(time.format(new Date(c.newest
					.lastModified()))) + "<br><font size=-1>" + escape(where)
					+ "</font></html>", true);
			boxes.add(box);
			list.add(box);
		}
		content.add(list, BorderLayout.CENTER);

		JButton restore = new JButton(frame.getResourceString("recovery_restore"));
		JButton discard = new JButton(frame.getResourceString("recovery_discard"));
		JButton later = new JButton(frame.getResourceString("recovery_later"));
		restore.addActionListener(e -> {
			dialog.dispose();
			for (int i = 0; i < candidates.size(); i++) {
				if (((JCheckBox) boxes.get(i)).isSelected()) {
					restore(frame, (Candidate) candidates.get(i));
				}
			}
		});
		discard.addActionListener(e -> {
			dialog.dispose();
			for (int i = 0; i < candidates.size(); i++) {
				if (((JCheckBox) boxes.get(i)).isSelected()) {
					delete((Candidate) candidates.get(i));
				}
			}
		});
		later.addActionListener(e -> dialog.dispose());
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		buttons.add(later);
		buttons.add(discard);
		buttons.add(restore);
		content.add(buttons, BorderLayout.SOUTH);

		dialog.setContentPane(content);
		dialog.getRootPane().setDefaultButton(restore);
		dialog.pack();
		dialog.setLocationRelativeTo(frame.getJFrame());
		dialog.setVisible(true);
	}

	/** Opens the newest automatic save as the original map. */
	private static void restore(FreeBranchMain frame, Candidate c) {
		Controller controller = frame.getController();
		try {
			ModeController current = controller.getModeController();
			ModeController loaded = current.load(c.newest);
			MindMap map = loaded.getMap();
			String backupEntry = map.getRestorable();
			if (map instanceof MindMapMapModel) {
				((MindMapMapModel) map).restoreFromBackup(c.original);
			}
			controller.getMapModuleManager().updateMapModuleName();
			controller.getLastOpenedList().remove(backupEntry);
			if (c.original != null) {
				controller.getLastOpenedList().mapOpened(
						controller.getMapModule());
			}
			delete(c);
		} catch (Exception e) {
			Resources.getInstance().logException(e);
			frame.out(frame.getResourceString("recovery_failed") + " "
					+ c.newest);
		}
	}

	private static String escape(String s) {
		return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;");
	}
}
