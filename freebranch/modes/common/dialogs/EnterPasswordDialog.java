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

package freebranch.modes.common.dialogs;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.function.Predicate;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.UIManager;

import freebranch.common.TextTranslator;
import freebranch.main.Tools;

/**
 * Asks for a password: a new one (typed twice, at least
 * {@link #MINIMUM_NEW_LENGTH} characters) or an existing one. Problems are
 * shown inside the dialog, which stays open until the password is accepted
 * or the dialog is cancelled. A caller can check an existing password
 * before the dialog closes ({@link #setPasswordCheck}).
 */
public class EnterPasswordDialog extends JDialog {

	public static final int CANCEL = -1;

	public static final int OK = 1;

	/** Minimum length of a new password. */
	public static final int MINIMUM_NEW_LENGTH = 8;

	private static final String KEY = "accessories/plugins/EncryptNode.properties_";

	private int result = CANCEL;

	private StringBuffer password = null;

	private final boolean enterTwoPasswords;

	private final TextTranslator mTranslator;

	private final JPasswordField mPassword = new JPasswordField(22);

	private final JPasswordField mRepeat = new JPasswordField(22);

	private final JLabel mError = new JLabel(" ");

	private Predicate<StringBuffer> mCheck;

	private String mCheckError;

	/**
	 * @param enterTwoPasswords
	 *            true: choose a new password (typed twice); false: enter an
	 *            existing one.
	 */
	public EnterPasswordDialog(JFrame caller, TextTranslator pTranslator,
			boolean enterTwoPasswords) {
		super(caller, "", true /* =modal */);
		this.mTranslator = pTranslator;
		this.enterTwoPasswords = enterTwoPasswords;
		setTitle(text(enterTwoPasswords ? "title_new" : "title_enter"));
		setContentPane(content());
		setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
		addWindowListener(new WindowAdapter() {
			public void windowClosing(WindowEvent we) {
				cancelPressed();
			}
		});
		Tools.addEscapeActionToDialog(this, new AbstractAction() {
			public void actionPerformed(ActionEvent pE) {
				cancelPressed();
			}
		});
		setResizable(false);
		pack();
		setLocationRelativeTo(caller);
	}

	/**
	 * Checks an entered password before the dialog closes (for example by
	 * unlocking with it). A refused password shows the error text and the
	 * dialog stays open.
	 */
	public void setPasswordCheck(Predicate<StringBuffer> check, String errorText) {
		mCheck = check;
		mCheckError = errorText;
	}

	private String text(String key) {
		return mTranslator.getText(KEY + key);
	}

	private JPanel content() {
		JPanel form = new JPanel(new GridBagLayout());
		form.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));
		int y = 0;
		row(form, y++, text("label_password"), mPassword);
		if (enterTwoPasswords) {
			row(form, y++, text("label_repeat"), mRepeat);
			JLabel hint = new JLabel("<html><body style='width:300px'>"
					+ text("hint_new") + "</body></html>");
			hint.setForeground(UIManager.getColor("Label.disabledForeground"));
			row(form, y++, null, hint);
		}
		Color error = UIManager.getColor("Component.error.focusedBorderColor");
		mError.setForeground(error != null ? error : Color.RED);
		row(form, y++, null, mError);
		for (JPasswordField f : new JPasswordField[] { mPassword, mRepeat }) {
			// FlatLaf: an eye button shows what was typed
			f.putClientProperty("JPasswordField.showRevealButton", Boolean.TRUE);
		}

		JButton ok = new JButton(text("6"));
		ok.addActionListener(e -> okPressed());
		JButton cancel = new JButton(text("7"));
		cancel.addActionListener(e -> cancelPressed());
		JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		buttons.setBorder(BorderFactory.createEmptyBorder(8, 14, 14, 14));
		buttons.add(cancel);
		buttons.add(ok);
		getRootPane().setDefaultButton(ok);

		JPanel content = new JPanel(new BorderLayout());
		content.add(form, BorderLayout.CENTER);
		content.add(buttons, BorderLayout.SOUTH);
		return content;
	}

	private static void row(JPanel form, int y, String label, JComponent field) {
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = y;
		c.anchor = GridBagConstraints.WEST;
		c.insets = new Insets(4, 0, 4, 10);
		if (label != null) {
			form.add(new JLabel(label), c);
			c.gridx = 1;
		} else {
			c.gridx = 0;
			c.gridwidth = 2;
		}
		c.weightx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(4, 0, 4, 0);
		form.add(field, c);
	}

	private void okPressed() {
		char[] first = mPassword.getPassword();
		char[] second = mRepeat.getPassword();
		try {
			if (enterTwoPasswords && first.length < MINIMUM_NEW_LENGTH) {
				showError(text("error_short"));
				return;
			}
			if (enterTwoPasswords && !Arrays.equals(first, second)) {
				showError(text("error_different"));
				mRepeat.setText("");
				mRepeat.requestFocusInWindow();
				return;
			}
			if (first.length == 0) {
				mPassword.requestFocusInWindow();
				return;
			}
			StringBuffer entered = new StringBuffer(first.length).append(first);
			if (mCheck != null) {
				setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
				boolean accepted;
				try {
					accepted = mCheck.test(entered);
				} finally {
					setCursor(Cursor.getDefaultCursor());
				}
				if (!accepted) {
					showError(mCheckError);
					mPassword.setText("");
					return;
				}
			}
			password = entered;
			result = OK;
			dispose();
		} finally {
			Arrays.fill(first, '\u0000');
			Arrays.fill(second, '\u0000');
		}
	}

	private void showError(String message) {
		mError.setText(message);
		mPassword.putClientProperty("JComponent.outline", "error");
		mPassword.requestFocusInWindow();
		pack();
	}

	private void cancelPressed() {
		password = null;
		result = CANCEL;
		dispose();
	}

	/**
	 * @return Returns the result.
	 */
	public int getResult() {
		return result;
	}

	/**
	 * @return Returns the password.
	 */
	public StringBuffer getPassword() {
		return password;
	}
}
