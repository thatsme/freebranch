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

import java.awt.event.ActionEvent;

import freebranch.modes.mindmapmode.MindMapController;
import freebranch.modes.mindmapmode.TemplateDialog;

/** File > New from Template...: a new map from one of the templates. */
public class NewFromTemplateAction extends FreeBranchAction {

	private final MindMapController mController;

	public NewFromTemplateAction(MindMapController pController) {
		super("new_from_template", (String) null, pController);
		mController = pController;
	}

	public void actionPerformed(ActionEvent e) {
		new TemplateDialog(mController).setVisible(true);
	}
}
