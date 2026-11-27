/*FreeBranch - mind mapping software based on FreeMind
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
package freebranch.modes.mindmapmode.actions;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.io.File;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import freebranch.main.Tools;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.modes.mindmapmode.Templates;

/**
 * File > Save as Template...: the current map becomes one of "My
 * templates" (File > New from Template), with a name and a description.
 */
public class SaveAsTemplateAction extends FreeBranchAction {

	private final MindMapController mController;

	public SaveAsTemplateAction(MindMapController pController) {
		super("save_as_template", (String) null, pController);
		mController = pController;
	}

	public void actionPerformed(ActionEvent e) {
		JTextField name = new JTextField(defaultName(), 28);
		JTextArea description = new JTextArea(3, 28);
		description.setLineWrap(true);
		description.setWrapStyleWord(true);
		JPanel panel = new JPanel(new GridBagLayout());
		GridBagConstraints c = new GridBagConstraints();
		c.gridx = 0;
		c.anchor = GridBagConstraints.WEST;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(2, 0, 2, 0);
		panel.add(new JLabel(mController.getText("template_name")), c);
		panel.add(name, c);
		c.insets = new Insets(10, 0, 2, 0);
		panel.add(new JLabel(mController.getText("template_description")), c);
		c.insets = new Insets(2, 0, 2, 0);
		panel.add(new JScrollPane(description), c);
		String title = mController.getText("save_as_template_title");
		while (true) {
			int answer = JOptionPane.showConfirmDialog(mController.getFrame()
					.getJFrame(), panel, title, JOptionPane.OK_CANCEL_OPTION,
					JOptionPane.PLAIN_MESSAGE);
			if (answer != JOptionPane.OK_OPTION) {
				return;
			}
			if (name.getText().trim().isEmpty()) {
				continue;
			}
			File target = Templates.fileFor(mController.getFrame(), name
					.getText());
			if (target.exists()
					&& JOptionPane.showConfirmDialog(mController.getFrame()
							.getJFrame(), Tools.expandPlaceholders(mController
							.getText("template_exists"), name.getText().trim()),
							title, JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
				continue;
			}
			try {
				Templates.save(mController, name.getText(), description
						.getText());
				mController.getFrame().out(Tools.expandPlaceholders(
						mController.getText("template_saved"), name.getText()
								.trim()));
			} catch (Exception ex) {
				freebranch.main.Resources.getInstance().logException(ex);
				mController.getController().errorMessage(ex.getMessage());
			}
			return;
		}
	}

	/** The map's file name, else the root text. */
	private String defaultName() {
		File file = mController.getMap().getFile();
		if (file != null) {
			return file.getName().replaceFirst("(?i)\\.mm$", "");
		}
		String text = mController.getRootNode().getPlainTextContent();
		return text == null ? "" : text.trim();
	}
}
