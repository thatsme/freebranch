/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2007  Christian Foltin, Dimitry Polivaev and others.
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
 *
 * Created on 31.07.2007
 */
/*$Id: OptionalDontShowMeAgainDialog.java,v 1.1.2.6 2009/12/09 21:57:39 christianfoltin Exp $*/

package freebranch.common;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.AbstractAction;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;

import freebranch.controller.Controller;
import freebranch.main.Resources;
import freebranch.main.Tools;

/**
 * Dialog with a decision that can be disabled.
 * 
 * @author foltin
 * 
 */
public class OptionalDontShowMeAgainDialog {
	public final static int ONLY_OK_SELECTION_IS_STORED = 0;
	public final static int BOTH_OK_AND_CANCEL_OPTIONS_ARE_STORED = 1;
	private final String mTitleId;
	private final String mMessageId;
	private final TextTranslator mTextTranslator;
	private final JFrame mParent;
	private int mResult = JOptionPane.CANCEL_OPTION;
	private JDialog mDialog;
	private JCheckBox mDontShowAgainBox;
	private final DontShowPropertyHandler mDontShowPropertyHandler;
	private final int mMessageType;
	private final Component mComponent;

	protected static java.util.logging.Logger logger = null;
	
	public interface DontShowPropertyHandler {
		/**
		 * @return accepted are the following values as return values: * ""
		 *         (means: show this dialog) * "true" (means: the answer was ok
		 *         and I want to remember that). * "false" (means: the answer
		 *         was cancel and I want to remember that).
		 */
		String getProperty();

		void setProperty(String pValue);
	}

	/**
	 * Standard property handler, if you have a controller and a property.
	 * 
	 */
	public static class StandardPropertyHandler implements
			DontShowPropertyHandler {
		private final Controller mController;
		private String mPropertyName;

		public StandardPropertyHandler(Controller pController,
				String pPropertyName) {
			mController = pController;
			mPropertyName = pPropertyName;

		}

		public String getProperty() {
			return mController.getProperty(mPropertyName);
		}

		public void setProperty(String pValue) {
			mController.setProperty(mPropertyName, pValue);
		}
	}

	public OptionalDontShowMeAgainDialog(JFrame pFrame, Component pComponent,
			String pMessageId, String pTitleId, TextTranslator pTextTranslator,
			DontShowPropertyHandler pDontShowPropertyHandler, int pMessageType) {
		if (logger == null) {
			logger = freebranch.main.Resources.getInstance().getLogger(
					this.getClass().getName());
		}
		mComponent = pComponent;
		mParent = pFrame;
		mMessageId = pMessageId;
		mTitleId = pTitleId;
		mTextTranslator = pTextTranslator;
		mDontShowPropertyHandler = pDontShowPropertyHandler;
		mMessageType = pMessageType;
	}

	/**
	 * @return an int from JOptionPane (eg. JOptionPane.OK_OPTION).
	 */
	public int getResult() {
		return mResult;
	}

	public OptionalDontShowMeAgainDialog show() {
		String property = mDontShowPropertyHandler.getProperty();
		if (Tools.safeEquals(property, "true")) {
			mResult = JOptionPane.OK_OPTION;
			return this;
		}
		if (Tools.safeEquals(property, "false")) {
			mResult = JOptionPane.CANCEL_OPTION;
			return this;
		}
		mDialog = null;
		mDialog = new JDialog(mParent, mTextTranslator.getText(mTitleId));
		mDialog.setModal(true);
		mDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
		AbstractAction cancelAction = new AbstractAction() {

			public void actionPerformed(ActionEvent pE) {
				close(JOptionPane.CANCEL_OPTION);
			}
		};
		AbstractAction okAction = new AbstractAction() {

			public void actionPerformed(ActionEvent pE) {
				close(JOptionPane.OK_OPTION);
			}
		};
		Tools.addEscapeActionToDialog(mDialog, cancelAction);
		mDialog.addWindowListener(new WindowAdapter() {
			public void windowClosing(WindowEvent pE) {
				close(JOptionPane.CANCEL_OPTION);
			}
		});
		// question icon and message, the check box, then No and Yes on the right
		javax.swing.JPanel body = new javax.swing.JPanel(new java.awt.BorderLayout(14, 10));
		body.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 6, 16));
		javax.swing.Icon question = javax.swing.UIManager
				.getIcon("OptionPane.questionIcon");
		if (question == null) {
			question = new ImageIcon(Resources.getInstance().getResource(
					"images/icons/help.png"));
		}
		JLabel icon = new JLabel(question);
		icon.setVerticalAlignment(JLabel.TOP);
		body.add(icon, java.awt.BorderLayout.WEST);
		String message = mTextTranslator.getText(mMessageId);
		body.add(new JLabel(message.startsWith("<html>") ? message
				: "<html><body style='width:340px'>"
						+ message.replace("&", "&amp;").replace("<", "&lt;")
								.replace("\n", "<br>")
						+ "</body></html>"), java.awt.BorderLayout.CENTER);
		String boxString;
		if (mMessageType == ONLY_OK_SELECTION_IS_STORED) {
			boxString = "OptionalDontShowMeAgainDialog.dontShowAgain";
		} else {
			boxString = "OptionalDontShowMeAgainDialog.rememberMyDescision";
		}
		mDontShowAgainBox = new JCheckBox(mTextTranslator.getText(boxString));
		Tools.setLabelAndMnemonic(mDontShowAgainBox, null);
		body.add(mDontShowAgainBox, java.awt.BorderLayout.SOUTH);

		JButton okButton = new JButton(
				mTextTranslator.getText("OptionalDontShowMeAgainDialog.ok"));
		Tools.setLabelAndMnemonic(okButton, null);
		okButton.addActionListener(okAction);
		JButton cancelButton = new JButton(
				mTextTranslator.getText("OptionalDontShowMeAgainDialog.cancel"));
		Tools.setLabelAndMnemonic(cancelButton, null);
		cancelButton.addActionListener(cancelAction);
		javax.swing.JPanel buttons = new javax.swing.JPanel(new java.awt.FlowLayout(
				java.awt.FlowLayout.RIGHT, 8, 0));
		buttons.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 16, 14, 16));
		buttons.add(cancelButton);
		buttons.add(okButton);

		javax.swing.JPanel content = new javax.swing.JPanel(new java.awt.BorderLayout());
		content.add(body, java.awt.BorderLayout.CENTER);
		content.add(buttons, java.awt.BorderLayout.SOUTH);
		mDialog.setContentPane(content);
		mDialog.getRootPane().setDefaultButton(okButton);
		mDialog.pack();
		if (mComponent != null) {
			Tools.setDialogLocationRelativeTo(mDialog, mComponent);
		} else {
			mDialog.setLocationRelativeTo(mDialog.getOwner());
		}
		mDialog.setVisible(true);
		return this;
	}

	private void close(int pResult) {
		mResult = pResult;
		if (mDontShowAgainBox.isSelected()) {
			if (mMessageType == ONLY_OK_SELECTION_IS_STORED) {
				if (mResult == JOptionPane.OK_OPTION) {
					mDontShowPropertyHandler.setProperty("true");
				}
			} else {
				mDontShowPropertyHandler
						.setProperty((mResult == JOptionPane.OK_OPTION) ? "true"
								: "false");
			}
		} else {
			mDontShowPropertyHandler.setProperty("");
		}
		mDialog.setVisible(false);
		mDialog.dispose();
	}
}
