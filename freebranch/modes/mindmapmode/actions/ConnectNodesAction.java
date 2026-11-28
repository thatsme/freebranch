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

import java.awt.Cursor;
import java.awt.event.ActionEvent;

import freebranch.modes.MindMapNode;
import freebranch.modes.mindmapmode.MindMapController;

/**
 * Node context menu > Connect to...: the next node clicked gets a connector
 * (arrow link) from the selected node. A click on empty map space cancels.
 */
public class ConnectNodesAction extends FreeBranchAction {

	private final MindMapController mController;
	/** the node the connector starts at, while waiting for the click */
	private MindMapNode mFrom;

	public ConnectNodesAction(MindMapController pController) {
		super("connect_nodes", (String) null, pController);
		mController = pController;
	}

	public void actionPerformed(ActionEvent e) {
		mFrom = mController.getSelected();
		if (mFrom == null) {
			return;
		}
		mController.getFrame().out(mController.getText("connect_nodes_hint"));
		mController.getView().setCursor(
				Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
	}

	/** True while waiting for the click on the node to connect to. */
	public boolean isWaiting() {
		return mFrom != null;
	}

	/**
	 * The node clicked while waiting: connects the start node to it (a click
	 * on the start node itself is ignored).
	 */
	public void nodeClicked(MindMapNode pTarget) {
		MindMapNode from = mFrom;
		stop();
		if (from != null && pTarget != null && pTarget != from) {
			mController.addLink(from, pTarget);
		}
	}

	/** Stops waiting (also when empty map space was clicked). */
	public void stop() {
		if (mFrom == null) {
			return;
		}
		mFrom = null;
		mController.getFrame().out("");
		mController.getView().setCursor(null);
	}
}
