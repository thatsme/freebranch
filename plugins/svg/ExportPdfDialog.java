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

package plugins.svg;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.print.PageFormat;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.UIManager;

import freebranch.controller.Controller;
import freebranch.main.Tools;

/**
 * Settings for File > Export > As PDF: the paper (or one page the size of
 * the map) and the orientation. Shown before the file is chosen; the last
 * choice is remembered.
 */
public class ExportPdfDialog extends JDialog {

	/** "Paper" meaning one page with the size of the map. */
	public static final String FIT = "fit";

	private static final String PORTRAIT = "portrait";
	private static final String LANDSCAPE = "landscape";
	private static final String PROP_PDF_PAGE_FORMAT = "pdf_page_format";
	private static final String PROP_PDF_PAGE_ORIENTATION = "pdf_page_orientation";

	private final Controller mController;
	private final JComboBox<String> mPaper;
	private final JToggleButton mPortrait;
	private final JToggleButton mLandscape;
	private final JLabel mHint = new JLabel(" ");
	private String mFormat;
	private int mOrientation = PageFormat.LANDSCAPE;
	private boolean mResult;

	public ExportPdfDialog(Frame owner, String[] formats, Controller controller) {
		super(owner, true);
		mController = controller;
		setTitle(text("ExportPdfDialog.PDF_Export_Settings"));

		String[] sorted = formats.clone();
		Arrays.sort(sorted);
		String[] items = new String[sorted.length + 1];
		items[0] = FIT;
		System.arraycopy(sorted, 0, items, 1, sorted.length);
		mPaper = new JComboBox<>(items);
		mPaper.setRenderer(new DefaultListCellRenderer() {
			public Component getListCellRendererComponent(JList list,
					Object value, int index, boolean isSelected,
					boolean cellHasFocus) {
				Object shown = FIT.equals(value) ? text("ExportPdfDialog.Fit")
						: value;
				return super.getListCellRendererComponent(list, shown, index,
						isSelected, cellHasFocus);
			}
		});
		mPaper.addActionListener(e -> update());

		mPortrait = new JToggleButton(text("ExportPdfDialog.Portrait"));
		mLandscape = new JToggleButton(text("ExportPdfDialog.Landscape"));
		mPortrait.putClientProperty("JButton.buttonType", "roundRect");
		mLandscape.putClientProperty("JButton.buttonType", "roundRect");
		ButtonGroup group = new ButtonGroup();
		group.add(mPortrait);
		group.add(mLandscape);

		JPanel form = new JPanel(new GridBagLayout());
		form.setBorder(BorderFactory.createEmptyBorder(14, 14, 4, 14));
		GridBagConstraints c = new GridBagConstraints();
		c.anchor = GridBagConstraints.WEST;
		c.insets = new Insets(4, 0, 4, 10);
		c.gridx = 0;
		c.gridy = 0;
		form.add(new JLabel(text("ExportPdfDialog.Paper")), c);
		c.gridx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.weightx = 1;
		c.insets = new Insets(4, 0, 4, 0);
		form.add(mPaper, c);
		c.gridx = 0;
		c.gridy = 1;
		c.fill = GridBagConstraints.NONE;
		c.weightx = 0;
		c.insets = new Insets(4, 0, 4, 10);
		form.add(new JLabel(text("ExportPdfDialog.Orientation")), c);
		JPanel orientation = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		orientation.add(mPortrait);
		orientation.add(javax.swing.Box.createHorizontalStrut(6));
		orientation.add(mLandscape);
		c.gridx = 1;
		c.insets = new Insets(4, 0, 4, 0);
		form.add(orientation, c);
		mHint.setForeground(UIManager.getColor("Label.disabledForeground"));
		mHint.setFont(mHint.getFont().deriveFont(mHint.getFont().getSize2D() - 1f));
		c.gridx = 0;
		c.gridy = 2;
		c.gridwidth = 2;
		c.insets = new Insets(8, 0, 0, 0);
		form.add(mHint, c);

		JButton export = new JButton(text("ExportPdfDialog.Export"));
		export.addActionListener(e -> ok());
		JButton cancel = new JButton(text("ExportPdfDialog.Cancel"));
		cancel.addActionListener(e -> dispose());
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		buttons.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));
		buttons.add(cancel);
		buttons.add(export);
		getRootPane().setDefaultButton(export);
		Tools.addEscapeActionToDialog(this);

		getContentPane().add(form, BorderLayout.CENTER);
		getContentPane().add(buttons, BorderLayout.SOUTH);

		initDefaults();
		update();
		pack();
		setResizable(false);
		setLocationRelativeTo(owner);
	}

	private String text(String key) {
		return mController.getResourceString(key);
	}

	private void initDefaults() {
		String storedFormat = mController.getProperty(PROP_PDF_PAGE_FORMAT);
		mPaper.setSelectedItem(storedFormat != null ? storedFormat : FIT);
		String storedOrientation = mController
				.getProperty(PROP_PDF_PAGE_ORIENTATION);
		(Tools.safeEquals(storedOrientation, PORTRAIT) ? mPortrait : mLandscape)
				.setSelected(true);
	}

	private void update() {
		boolean fit = FIT.equals(mPaper.getSelectedItem());
		mPortrait.setEnabled(!fit);
		mLandscape.setEnabled(!fit);
		mHint.setText(text(fit ? "ExportPdfDialog.Fit_hint"
				: "ExportPdfDialog.Paper_hint"));
	}

	private void ok() {
		mFormat = (String) mPaper.getSelectedItem();
		mOrientation = mPortrait.isSelected() ? PageFormat.PORTRAIT
				: PageFormat.LANDSCAPE;
		mController.setProperty(PROP_PDF_PAGE_FORMAT, mFormat);
		mController.setProperty(PROP_PDF_PAGE_ORIENTATION,
				mOrientation == PageFormat.PORTRAIT ? PORTRAIT : LANDSCAPE);
		mResult = true;
		setVisible(false);
	}

	/** The chosen paper ("A4"...) or {@link #FIT}. */
	public String getFormat() {
		return mFormat;
	}

	/** PageFormat.LANDSCAPE or PageFormat.PORTRAIT. */
	public int getOrientation() {
		return mOrientation;
	}

	public void setOrientation(int orientation) {
		mOrientation = orientation;
	}

	/** False when the dialog was cancelled. */
	public boolean getResult() {
		return mResult;
	}
}
