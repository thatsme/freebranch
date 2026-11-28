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

package accessories.plugins.util.xslt;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;

import freebranch.main.FreeBranchMain;
import freebranch.main.Tools;
import freebranch.modes.MindMap;
import freebranch.modes.ModeController;

/**
 * File > Export > Using XSLT: choose a stylesheet (your own, from the
 * stylesheets folder in FreeBranch's user folder, or a built-in one) and the
 * file to write. "Copy to edit" puts a copy of a built-in stylesheet into
 * your folder to change it.
 */
public class StylesheetExportDialog extends JDialog {

	private static final String STORE_XSLT = "accessories.plugins.util.xslt.ExportDialog.store.xslt";
	private static final String STORE_DIR = "accessories.plugins.util.xslt.ExportDialog.store.dir";

	/** Built-in stylesheets that work on their own (no extra files). */
	static final String[] BUILT_IN = { "ticket-report.xsl", "mm2csv.xsl",
			"mm2text.xsl", "mm2opml.xsl", "mm2latex.xsl", "mm2latexartcl.xsl",
			"mm2latexbook.xsl", "mm2msp_utf8.xsl", "mm2tjitasks.xsl",
			"mm2tjiresources.xsl" };

	/** A stylesheet in the list. */
	public static final class Entry {
		public final String name;
		public final URL url;
		public final boolean builtIn;
		public final File file;

		Entry(String name, URL url, boolean builtIn, File file) {
			this.name = name;
			this.url = url;
			this.builtIn = builtIn;
			this.file = file;
		}

		String key() {
			return builtIn ? "builtin:" + name : file.getAbsolutePath();
		}
	}

	private final ModeController mController;
	private final FreeBranchMain mFrame;
	private final MindMap mMap;
	private final File mFolder;
	private final JComboBox<Entry> mStylesheets = new JComboBox<>();
	/** The file name only; the folder is mTargetDir (no paths on screen). */
	private final JTextField mTarget = new JTextField(32);
	private File mTargetDir;
	private final JLabel mFolderLabel = new JLabel(" ");
	private final JButton mCopy;
	private final javax.swing.JCheckBox mUseAsReport;
	/** True while the target name follows the chosen stylesheet. */
	private boolean mTargetSuggested = true;

	public StylesheetExportDialog(ModeController controller) {
		super(controller.getFrame().getJFrame(), true);
		mController = controller;
		mFrame = controller.getFrame();
		mMap = controller.getMap();
		mFolder = userFolder(mFrame);
		setTitle(text("stylesheet_export_title"));

		mStylesheets.setRenderer(new DefaultListCellRenderer() {
			public Component getListCellRendererComponent(JList list,
					Object value, int index, boolean isSelected,
					boolean cellHasFocus) {
				Entry e = (Entry) value;
				String label = e == null ? "" : e.builtIn ? e.name + "   ("
						+ text("stylesheet_export_builtin") + ")" : e.name;
				return super.getListCellRendererComponent(list, label, index,
						isSelected, cellHasFocus);
			}
		});
		mStylesheets.addActionListener(e -> stylesheetChanged());
		mTarget.getDocument().addDocumentListener(
				new javax.swing.event.DocumentListener() {
					public void insertUpdate(javax.swing.event.DocumentEvent e) {
						typed();
					}

					public void removeUpdate(javax.swing.event.DocumentEvent e) {
						typed();
					}

					public void changedUpdate(javax.swing.event.DocumentEvent e) {
					}
				});

		JButton browseXsl = new JButton(text("stylesheet_export_browse"));
		browseXsl.addActionListener(e -> browseStylesheet());
		JButton openFolder = new JButton(text("stylesheet_export_open_folder"));
		openFolder.addActionListener(e -> openFolder());
		mCopy = new JButton(text("stylesheet_export_copy"));
		mCopy.setToolTipText(text("stylesheet_export_copy_tip"));
		mCopy.addActionListener(e -> copyToEdit());
		JButton browseTarget = new JButton(text("stylesheet_export_browse"));
		browseTarget.addActionListener(e -> browseTarget());

		JPanel form = new JPanel(new GridBagLayout());
		form.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));
		GridBagConstraints c = new GridBagConstraints();
		c.insets = new Insets(4, 0, 4, 8);
		c.anchor = GridBagConstraints.WEST;
		c.gridx = 0;
		c.gridy = 0;
		form.add(new JLabel(text("stylesheet_export_stylesheet")), c);
		c.gridx = 1;
		c.weightx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		form.add(mStylesheets, c);
		c.gridx = 2;
		c.weightx = 0;
		c.insets = new Insets(4, 0, 4, 0);
		form.add(browseXsl, c);

		JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		actions.add(mCopy);
		actions.add(javax.swing.Box.createHorizontalStrut(6));
		actions.add(openFolder);
		c.gridx = 1;
		c.gridy = 1;
		c.gridwidth = 2;
		c.insets = new Insets(0, 0, 10, 0);
		form.add(actions, c);

		c.gridx = 0;
		c.gridy = 2;
		c.gridwidth = 1;
		c.fill = GridBagConstraints.NONE;
		c.insets = new Insets(4, 0, 4, 8);
		form.add(new JLabel(text("stylesheet_export_save_as")), c);
		c.gridx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1;
		form.add(mTarget, c);
		c.gridx = 2;
		c.weightx = 0;
		c.insets = new Insets(4, 0, 4, 0);
		form.add(browseTarget, c);
		mFolderLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
		c.gridx = 1;
		c.gridy = 3;
		c.insets = new Insets(0, 2, 0, 0);
		form.add(mFolderLabel, c);

		// no paths shown: they contain the user's name
		mUseAsReport = new javax.swing.JCheckBox(text("stylesheet_export_use_as_report"));
		mUseAsReport.setToolTipText(text("stylesheet_export_use_as_report_tip"));
		c.gridx = 1;
		c.gridy = 4;
		c.insets = new Insets(6, 0, 0, 0);
		form.add(mUseAsReport, c);

		JLabel hint = new JLabel("<html><body style='width:430px'>"
				+ text("stylesheet_export_hint") + "</body></html>");
		hint.setForeground(UIManager.getColor("Label.disabledForeground"));
		hint.setFont(hint.getFont().deriveFont(hint.getFont().getSize2D() - 1f));
		c.gridx = 0;
		c.gridy = 5;
		c.gridwidth = 3;
		c.insets = new Insets(10, 0, 0, 0);
		form.add(hint, c);

		JButton export = new JButton(text("stylesheet_export_export"));
		export.addActionListener(e -> export());
		JButton cancel = new JButton(text("stylesheet_export_cancel"));
		cancel.addActionListener(e -> dispose());
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		buttons.setBorder(BorderFactory.createEmptyBorder(8, 14, 14, 14));
		buttons.add(cancel);
		buttons.add(export);
		getRootPane().setDefaultButton(export);
		Tools.addEscapeActionToDialog(this);

		getContentPane().add(form, BorderLayout.CENTER);
		getContentPane().add(buttons, BorderLayout.SOUTH);

		fill(mFrame.getProperty(STORE_XSLT));
		pack();
		setLocationRelativeTo(mFrame.getJFrame());
	}

	private String text(String key) {
		return mFrame.getResourceString(key);
	}

	private static String escape(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;");
	}

	/**
	 * The name a map keeps for a stylesheet: built-in and own ones by name,
	 * others relative to the map when possible (no absolute paths in maps).
	 */
	String reportName(Entry e) {
		if (e.builtIn || mFolder.equals(e.file.getParentFile())) {
			return e.name;
		}
		if (mMap != null && mMap.getFile() != null) {
			try {
				return mMap.getFile().getParentFile().toPath().relativize(
						e.file.toPath()).toString().replace(File.separatorChar, '/');
			} catch (Exception ex) {
				// another drive: keep the name only
			}
		}
		return e.name;
	}

	/**
	 * The stylesheet a map names (map setting "report"): from the user's
	 * stylesheets folder, else built-in, else next to the map; or null.
	 */
	public static Entry resolve(String name, File mapFile, FreeBranchMain frame) {
		File own = new File(userFolder(frame), name);
		try {
			if (own.isFile()) {
				return new Entry(own.getName(), own.toURI().toURL(), false, own);
			}
			for (String builtIn : BUILT_IN) {
				if (builtIn.equals(name)) {
					URL url = frame.getResource("accessories/" + name);
					return url == null ? null : new Entry(name, url, true, null);
				}
			}
			if (mapFile != null) {
				File near = new File(mapFile.getParentFile(), name);
				if (near.isFile()) {
					return new Entry(near.getName(), near.toURI().toURL(), false,
							near);
				}
			}
		} catch (Exception e) {
			// not found
		}
		return null;
	}

	/** The folder for the user's stylesheets (created when missing). */
	public static File userFolder(FreeBranchMain frame) {
		File folder = new File(frame.getFreeBranchDirectory(), "stylesheets");
		folder.mkdirs();
		return folder;
	}

	/** The user's stylesheets first, then the built-in ones. */
	static List<Entry> entries(File folder, FreeBranchMain frame) {
		List<Entry> list = new ArrayList<>();
		File[] own = folder.listFiles((dir, name) -> name.toLowerCase(
				Locale.ROOT).endsWith(".xsl")
				|| name.toLowerCase(Locale.ROOT).endsWith(".xslt"));
		if (own != null) {
			Arrays.sort(own);
			for (File f : own) {
				try {
					list.add(new Entry(f.getName(), f.toURI().toURL(), false, f));
				} catch (Exception e) {
					// skip
				}
			}
		}
		for (String name : BUILT_IN) {
			URL url = frame.getResource("accessories/" + name);
			if (url != null) {
				list.add(new Entry(name, url, true, null));
			}
		}
		return list;
	}

	private void fill(String select) {
		mStylesheets.removeAllItems();
		Entry chosen = null;
		for (Entry e : entries(mFolder, mFrame)) {
			mStylesheets.addItem(e);
			if (e.key().equals(select)) {
				chosen = e;
			}
		}
		if (chosen == null && select != null && !select.startsWith("builtin:")
				&& new File(select).isFile()) {
			// a stylesheet chosen elsewhere last time
			chosen = external(new File(select));
		}
		if (chosen != null) {
			mStylesheets.setSelectedItem(chosen);
		}
		stylesheetChanged();
	}

	private Entry external(File f) {
		try {
			Entry e = new Entry(f.getName(), f.toURI().toURL(), false, f);
			mStylesheets.addItem(e);
			return e;
		} catch (Exception ex) {
			return null;
		}
	}

	private Entry selected() {
		return (Entry) mStylesheets.getSelectedItem();
	}

	private void stylesheetChanged() {
		Entry e = selected();
		mCopy.setEnabled(e != null && e.builtIn);
		if (mUseAsReport != null) {
			String report = freebranch.modes.attributes.MapSettings.get(mMap,
					freebranch.modes.attributes.MapSettings.REPORT);
			mUseAsReport.setSelected(e != null && reportName(e).equals(report));
		}
		if (e != null && (mTargetSuggested || mTarget.getText().trim().isEmpty())) {
			suggestTarget(e);
		}
	}

	private boolean mSettingTarget;

	private void typed() {
		if (!mSettingTarget) {
			mTargetSuggested = false;
		}
	}

	/** The map's name with the stylesheet's extension, in the last folder. */
	private void suggestTarget(Entry e) {
		String dir = mFrame.getProperty(STORE_DIR);
		File folder = dir != null && new File(dir).isDirectory() ? new File(dir)
				: mMap != null && mMap.getFile() != null ? mMap.getFile()
						.getParentFile() : new File(System.getProperty("user.home"));
		String base = mMap != null && mMap.getFile() != null ? mMap.getFile()
				.getName().replaceFirst("\\.mm$", "") : "map";
		mTargetDir = folder;
		mSettingTarget = true;
		mTarget.setText(base + "." + extension(e));
		mSettingTarget = false;
		mTargetSuggested = true;
		updateFolderLabel();
	}

	/** "in folder: <name>": only the folder's own name, never the path. */
	private void updateFolderLabel() {
		String name;
		if (mTargetDir == null) {
			name = "";
		} else if (mTargetDir.equals(new File(System.getProperty("user.home")))) {
			name = text("stylesheet_export_home");
		} else {
			name = mTargetDir.getName().isEmpty() ? mTargetDir.getPath()
					: mTargetDir.getName();
		}
		mFolderLabel.setText(MessageFormat.format(text("stylesheet_export_in"),
				name));
	}

	/** The file to write: the typed name in the chosen folder. */
	private File target() {
		String name = mTarget.getText().trim();
		File typed = new File(name);
		if (typed.isAbsolute() || mTargetDir == null) {
			return typed;
		}
		return new File(mTargetDir, name);
	}

	private static final Pattern OUTPUT_METHOD = Pattern
			.compile("<xsl:output[^>]*\\smethod\\s*=\\s*[\"'](\\w+)[\"']");

	/** File extension for the result of a stylesheet. */
	public static String extension(Entry e) {
		String n = e.name.toLowerCase(Locale.ROOT);
		if (n.contains("csv")) {
			return "csv";
		}
		if (n.contains("latex")) {
			return "tex";
		}
		if (n.contains("tji")) {
			return "tji";
		}
		if (n.contains("opml")) {
			return "opml";
		}
		try (InputStream in = e.url.openStream()) {
			Matcher m = OUTPUT_METHOD.matcher(new String(in.readAllBytes(),
					StandardCharsets.UTF_8));
			if (m.find()) {
				String method = m.group(1).toLowerCase(Locale.ROOT);
				return method.equals("text") ? "txt" : method.equals("xml") ? "xml"
						: "html";
			}
		} catch (Exception ex) {
			// fall through
		}
		return "html";
	}

	private void browseStylesheet() {
		freebranch.modes.FreeBranchFileDialog chooser = mController
				.getFileChooser(new freebranch.main.ExampleFileFilter(
						new String[] { "xsl", "xslt" }, "XSLT"));
		chooser.setCurrentDirectory(mFolder);
		if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
			File f = chooser.getSelectedFile();
			for (int i = 0; i < mStylesheets.getItemCount(); i++) {
				Entry e = mStylesheets.getItemAt(i);
				if (f.equals(e.file)) {
					mStylesheets.setSelectedIndex(i);
					return;
				}
			}
			Entry e = external(f);
			if (e != null) {
				mStylesheets.setSelectedItem(e);
			}
		}
	}

	private void browseTarget() {
		File current = target();
		freebranch.modes.FreeBranchFileDialog chooser = mController
				.getFileChooser(null);
		if (current.getParentFile() != null) {
			chooser.setCurrentDirectory(current.getParentFile());
		}
		chooser.setSelectedFile(current);
		if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
			File chosen = chooser.getSelectedFile();
			mTargetDir = chosen.getParentFile();
			mSettingTarget = true;
			mTarget.setText(chosen.getName());
			mSettingTarget = false;
			mTargetSuggested = false;
			updateFolderLabel();
		}
	}

	private void openFolder() {
		try {
			Desktop.getDesktop().open(mFolder);
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
		}
	}

	/** Copies the built-in stylesheet into the user's folder and selects it. */
	private void copyToEdit() {
		Entry e = selected();
		if (e == null || !e.builtIn) {
			return;
		}
		File copy = new File(mFolder, e.name);
		for (int i = 2; copy.exists(); i++) {
			copy = new File(mFolder, e.name.replaceFirst("\\.xsl$", "") + "-"
					+ i + ".xsl");
		}
		try (InputStream in = e.url.openStream()) {
			Files.copy(in, copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception ex) {
			JOptionPane.showMessageDialog(this, ex.toString(), getTitle(),
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		fill(copy.getAbsolutePath());
		JOptionPane.showMessageDialog(this, MessageFormat.format(
				text("stylesheet_export_copied"), copy.getName()), getTitle(),
				JOptionPane.INFORMATION_MESSAGE);
		openFolder();
	}

	private void export() {
		Entry e = selected();
		if (e == null || mTarget.getText().trim().isEmpty()) {
			return;
		}
		File target = target();
		if (target.exists()
				&& JOptionPane.showConfirmDialog(this, MessageFormat.format(
						text("stylesheet_export_overwrite"), target.getName()),
						getTitle(), JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
			return;
		}
		String error = new XmlExporter().transform(mMap, e.url, target);
		if (error != null) {
			// stay open: fix the stylesheet and try again
			JOptionPane.showMessageDialog(this, error, getTitle(),
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		mFrame.setProperty(STORE_XSLT, e.key());
		if (mUseAsReport.isSelected()) {
			// File > Export > "Report: name" for this map from now on
			freebranch.modes.attributes.MapSettings.set(mMap,
					freebranch.modes.attributes.MapSettings.REPORT, reportName(e));
		}
		if (target.getParentFile() != null) {
			mFrame.setProperty(STORE_DIR, target.getParentFile().getPath());
		}
		dispose();
		if (XmlExporter.isHtml(target)) {
			try {
				mFrame.openDocument(Tools.fileToUrl(target));
			} catch (Exception ex) {
				freebranch.main.Resources.getInstance().logException(ex);
			}
		}
	}
}
