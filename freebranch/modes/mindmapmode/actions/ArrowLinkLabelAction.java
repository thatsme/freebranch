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

import javax.swing.JOptionPane;

import freebranch.controller.actions.generated.instance.ArrowLinkLabelXmlAction;
import freebranch.controller.actions.generated.instance.XmlAction;
import freebranch.modes.ArrowLinkAdapter;
import freebranch.modes.MindMapArrowLink;
import freebranch.modes.MindMapLink;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.modes.mindmapmode.actions.xml.ActionPair;
import freebranch.modes.mindmapmode.actions.xml.ActorXml;

/**
 * Connector context menu > Edit Label...: the text shown in the middle of
 * a connector (arrow link). Undoable, and exchanged in shared maps like
 * every action.
 */
public class ArrowLinkLabelAction extends FreeBranchAction implements ActorXml {

	private final MindMapController mController;
	private final MindMapArrowLink mArrowLink;

	public ArrowLinkLabelAction(MindMapController pController,
			MindMapArrowLink pArrowLink) {
		super("arrow_link_label", (String) null, pController);
		mController = pController;
		mArrowLink = pArrowLink;
		addActor(this);
	}

	public void actionPerformed(ActionEvent e) {
		Object input = JOptionPane.showInputDialog(mController.getView(),
				mController.getText("arrow_link_label_prompt"),
				mController.getText("arrow_link_label"),
				JOptionPane.PLAIN_MESSAGE, null, null,
				mArrowLink.getMiddleLabel());
		if (input != null) {
			setLabel(mArrowLink, input.toString());
		}
	}

	/** Sets the label of a connector (null or blank removes it). */
	public void setLabel(MindMapArrowLink pArrowLink, String pLabel) {
		String label = normalize(pLabel);
		String old = pArrowLink.getMiddleLabel();
		if (label == null ? old == null : label.equals(old)) {
			return;
		}
		mController.doTransaction((String) getValue(NAME), new ActionPair(
				create(pArrowLink, label), create(pArrowLink, old)));
	}

	public void act(XmlAction pAction) {
		if (pAction instanceof ArrowLinkLabelXmlAction) {
			ArrowLinkLabelXmlAction action = (ArrowLinkLabelXmlAction) pAction;
			MindMapLink link = mController.getMap().getLinkRegistry()
					.getLinkForId(action.getId());
			((ArrowLinkAdapter) link).setMiddleLabel(action.getLabel());
			mController.nodeChanged(link.getSource());
		}
	}

	public Class getDoActionClass() {
		return ArrowLinkLabelXmlAction.class;
	}

	private static ArrowLinkLabelXmlAction create(MindMapLink pLink,
			String pLabel) {
		ArrowLinkLabelXmlAction action = new ArrowLinkLabelXmlAction();
		action.setId(pLink.getUniqueId());
		action.setLabel(pLabel);
		return action;
	}

	private static String normalize(String pLabel) {
		return pLabel == null || pLabel.trim().isEmpty() ? null : pLabel.trim();
	}
}
