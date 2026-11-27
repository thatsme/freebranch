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
 * Created on 08.05.2005
 *
 */
package freebranch.controller.filter.condition;

import java.util.Vector;

import javax.swing.JComponent;
import javax.swing.JLabel;

import freebranch.controller.Controller;
import freebranch.controller.filter.FilterController;
import freebranch.main.Resources;
import freebranch.main.Tools;
import freebranch.main.XMLElement;
import freebranch.modes.MindMapNode;

/**
 * @author dimitri 08.05.2005
 */
public class ConjunctConditions implements Condition {

	static final String NAME = "conjunct_condition";
	private Object[] conditions;

	/**
     *
     */
	public ConjunctConditions(Object[] conditions) {
		this.conditions = conditions;
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see
	 * freebranch.controller.filter.condition.Condition#checkNode(freebranch.modes
	 * .MindMapNode)
	 */
	public boolean checkNode(Controller c, MindMapNode node) {
		int i;
		for (i = 0; i < conditions.length; i++) {
			Condition cond = (Condition) conditions[i];
			if (!cond.checkNode(c, node))
				return false;
		}
		return true;
	}

	/*
	 * (non-Javadoc)
	 * 
	 * @see
	 * freebranch.controller.filter.condition.Condition#getListCellRendererComponent
	 * ()
	 */
	public JComponent getListCellRendererComponent() {
		JCondition component = new JCondition();
		component.add(new JLabel("("));
		Condition cond = (Condition) conditions[0];
		JComponent rendererComponent = cond.getListCellRendererComponent();
		rendererComponent.setOpaque(false);
		component.add(rendererComponent);
		int i;
		for (i = 1; i < conditions.length; i++) {
			final String and = Tools.removeMnemonic(Resources.getInstance()
					.getResourceString("filter_and"));
			String text = ' ' + and + ' ';
			component.add(new JLabel(text));
			cond = (Condition) conditions[i];
			rendererComponent = cond.getListCellRendererComponent();
			rendererComponent.setOpaque(false);
			component.add(rendererComponent);
		}
		component.add(new JLabel(")"));
		return component;
	}

	public void save(XMLElement element) {
		XMLElement child = new XMLElement();
		child.setName(NAME);
		for (int i = 0; i < conditions.length; i++) {
			Condition cond = (Condition) conditions[i];
			cond.save(child);
		}
		element.addChild(child);
	}

	static Condition load(XMLElement element) {
		final Vector children = element.getChildren();
		Object[] conditions = new Object[children.size()];
		for (int i = 0; i < conditions.length; i++) {
			Condition cond = FilterController.getConditionFactory()
					.loadCondition((XMLElement) children.get(i));
			conditions[i] = cond;
		}
		return new ConjunctConditions(conditions);
	}
}
