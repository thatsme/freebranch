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

import freebranch.controller.actions.generated.instance.ArrowLinkShapeXmlAction;
import freebranch.controller.actions.generated.instance.XmlAction;
import freebranch.modes.ArrowLinkAdapter;
import freebranch.modes.MindMapArrowLink;
import freebranch.modes.MindMapLink;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.modes.mindmapmode.actions.xml.ActionPair;
import freebranch.modes.mindmapmode.actions.xml.ActorXml;

/**
 * Arrow link context menu > Curve / Polyline / Straight Line: the shape of
 * a connector. The polyline runs through the connector's two control
 * points, which are dragged as for the curve. Undoable, and exchanged in
 * shared maps like every action.
 */
public class ArrowLinkShapeAction extends FreeBranchAction implements ActorXml {

	private final MindMapController mController;
	private final MindMapArrowLink mArrowLink;
	private final String mShape;

	/**
	 * @param pShape
	 *            the shape this menu item sets (MindMapArrowLink.SHAPE_*)
	 */
	public ArrowLinkShapeAction(MindMapController pController,
			MindMapArrowLink pArrowLink, String pShape) {
		super(textKey(pShape), (String) null, pController);
		mController = pController;
		mArrowLink = pArrowLink;
		mShape = pShape;
		addActor(this);
	}

	private static String textKey(String pShape) {
		if (MindMapArrowLink.SHAPE_LINE.equals(pShape)) {
			return "arrow_link_shape_line";
		}
		if (MindMapArrowLink.SHAPE_POLYLINE.equals(pShape)) {
			return "arrow_link_shape_polyline";
		}
		return "arrow_link_shape_curve";
	}

	public void actionPerformed(ActionEvent e) {
		setShape(mArrowLink, mShape);
	}

	/** Sets the shape of a connector (MindMapArrowLink.SHAPE_*). */
	public void setShape(MindMapArrowLink pArrowLink, String pShape) {
		String old = pArrowLink.getShape();
		if (old.equals(pShape)) {
			return;
		}
		mController.doTransaction((String) getValue(NAME), new ActionPair(
				create(pArrowLink, pShape), create(pArrowLink, old)));
	}

	public void act(XmlAction pAction) {
		if (pAction instanceof ArrowLinkShapeXmlAction) {
			ArrowLinkShapeXmlAction action = (ArrowLinkShapeXmlAction) pAction;
			MindMapLink link = mController.getMap().getLinkRegistry()
					.getLinkForId(action.getId());
			((ArrowLinkAdapter) link).setShape(action.getShape());
			mController.nodeChanged(link.getSource());
			mController.nodeChanged(link.getTarget());
		}
	}

	public Class getDoActionClass() {
		return ArrowLinkShapeXmlAction.class;
	}

	private static ArrowLinkShapeXmlAction create(MindMapLink pLink,
			String pShape) {
		ArrowLinkShapeXmlAction action = new ArrowLinkShapeXmlAction();
		action.setId(pLink.getUniqueId());
		// the curve is the default: no attribute
		action.setShape(MindMapArrowLink.SHAPE_CURVE.equals(pShape) ? null
				: pShape);
		return action;
	}
}
