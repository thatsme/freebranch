/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2006 Joerg Mueller, Daniel Polansky, Christian Foltin, Dimitri Polivaev and others.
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
/*
 * Created on 29.01.2006
 * Created by Dimitri Polivaev
 */
package freebranch.modes.mindmapmode.attributeactors;

import freebranch.controller.actions.generated.instance.InsertAttributeElementaryAction;
import freebranch.controller.actions.generated.instance.XmlAction;
import freebranch.modes.NodeAdapter;
import freebranch.modes.attributes.Attribute;
import freebranch.modes.attributes.NodeAttributeTableModel;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.modes.mindmapmode.actions.xml.AbstractActorXml;
import freebranch.modes.mindmapmode.actions.xml.ActionPair;

public class InsertAttributeActor extends AbstractActorXml {

	public InsertAttributeActor(MindMapController mindMapModeController) {
		super(mindMapModeController);
	}

	public XmlAction createAction(NodeAttributeTableModel model, int row,
			String name, String value) {
		InsertAttributeElementaryAction action = new InsertAttributeElementaryAction();
		action.setNode(getNodeID(model.getNode()));
		action.setRow(row);
		action.setName(name);
		action.setValue(value);
		return action;
	}

	public ActionPair createActionPair(NodeAttributeTableModel model, int row,
			String name, String value) {
		ActionPair actionPair = new ActionPair(
				createAction(model, row, name, value),
				((MindMapModeAttributeController) getAttributeController()).removeAttributeActor
						.createAction(model, row));
		return actionPair;
	}

	public void act(XmlAction action) {
		if (action instanceof InsertAttributeElementaryAction) {
			InsertAttributeElementaryAction insertAttributeAction = (InsertAttributeElementaryAction) action;
			NodeAdapter node = getNode(insertAttributeAction.getNode());
			node.createAttributeTableModel();
			act(node.getAttributes(),
					insertAttributeAction.getRow(),
					insertAttributeAction.getName(),
					insertAttributeAction.getValue());
		}

	}

	private void act(NodeAttributeTableModel model, int row, String name,
			String value) {
		Attribute newAttribute = new Attribute(name, value);
		model.getAttributes().add(row, newAttribute);
		model.enableStateIcon();
		model.fireTableRowsInserted(row, row);
	}

	public Class getDoActionClass() {
		return InsertAttributeElementaryAction.class;
	}

}
