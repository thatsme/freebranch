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

package freebranch.modes.common.actions;

import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;
import javax.swing.ImageIcon;

import freebranch.controller.SideBar;
import freebranch.modes.ControllerAdapter;

/**
 * Edit > Find (Ctrl+F): opens the Search panel of the side bar, which lists
 * every matching node (also in folded branches and notes).
 */
public class FindAction extends AbstractAction {

	private final ControllerAdapter controller;

	public FindAction(ControllerAdapter controller) {
		super(controller.getText("find"), new ImageIcon(
				controller.getResource("images/filefind.png")));
		this.controller = controller;
	}

	public void actionPerformed(ActionEvent e) {
		controller.getController().getSideBar().show(SideBar.SEARCH);
	}

	/**
	 * Edit > Find next (Ctrl+G): shows the next result of the Search panel
	 * (opens the panel when there is no search yet).
	 */
	public static class FindNextAction extends AbstractAction {
		private final ControllerAdapter controller;

		public FindNextAction(ControllerAdapter controller, FindAction find) {
			super(controller.getText("find_next"));
			this.controller = controller;
		}

		public void actionPerformed(ActionEvent e) {
			controller.getController().getSideBar().findNext();
		}
	}
}
