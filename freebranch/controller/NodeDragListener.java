/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2001  Joerg Mueller <joergmueller@bigfoot.com>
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

package freebranch.controller;

import java.awt.Cursor;
import java.awt.datatransfer.Transferable;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DragGestureEvent;
import java.awt.dnd.DragGestureListener;
import java.awt.dnd.DragSource;
import java.awt.dnd.DragSourceDragEvent;
import java.awt.dnd.DragSourceDropEvent;
import java.awt.dnd.DragSourceEvent;
import java.awt.dnd.DragSourceListener;
import java.awt.Point;
import java.awt.event.InputEvent;

import freebranch.main.Resources;
import freebranch.main.Tools;
import freebranch.modes.MindMapNode;
import freebranch.view.mindmapview.MainView;

/**
 * The NodeDragListener which belongs to every NodeView
 */
public class NodeDragListener implements DragGestureListener {

	private final Controller c;

	/** the node of the running drag and where it was grabbed (in its view) */
	private static MainView sDraggedMainView;
	private static Point sDragOrigin;

	/** The node being dragged, or null when no node drag is running. */
	public static MainView getDraggedMainView() {
		return sDraggedMainView;
	}

	/** Where the dragged node was grabbed, relative to its main view. */
	public static Point getDragOrigin() {
		return sDragOrigin == null ? null : new Point(sDragOrigin);
	}

	public NodeDragListener(Controller controller) {
		c = controller;
	}

	public Cursor getCursorByAction(int dragAction) {
		switch (dragAction) {
		case DnDConstants.ACTION_COPY:
			return DragSource.DefaultCopyDrop;
		case DnDConstants.ACTION_LINK:
			return DragSource.DefaultLinkDrop;
		default:
			return DragSource.DefaultMoveDrop;
		}
	}

	public void dragGestureRecognized(DragGestureEvent e) {
		if (!Resources.getInstance().getBoolProperty("draganddrop"))
			return;

		MindMapNode node = ((MainView) e.getComponent()).getNodeView()
				.getModel();
		if (node.isRoot())
			return;

		// Transferable t; // = new StringSelection("");
		String dragAction = "MOVE";

		Cursor cursor = getCursorByAction(e.getDragAction());

		int modifiersEx = e.getTriggerEvent().getModifiersEx();
		boolean macLinkAction = Tools.isMacOsX()
				&& ((modifiersEx & InputEvent.BUTTON1_DOWN_MASK) != 0)
				&& e.getTriggerEvent().isMetaDown();
		boolean otherOsLinkAction = (modifiersEx & InputEvent.BUTTON3_DOWN_MASK) != 0;
		if (macLinkAction || otherOsLinkAction) {
			// Change drag action
			cursor = DragSource.DefaultLinkDrop;
			dragAction = "LINK";
		}

		if ((modifiersEx & InputEvent.BUTTON2_DOWN_MASK) != 0) {
			// Change drag action
			cursor = DragSource.DefaultCopyDrop;
			dragAction = "COPY";
		}

		Transferable t = c.getModeController().copy();
		// new MindMapNodesSelection("Ahoj","Ahoj","Ahoj", dragAction);
		((MindMapNodesSelection) t).setDropAction(dragAction);
		// public void setDropAction(String dropActionContent) {

		// starts the dragging
		// DragSource dragSource = DragSource.getDefaultDragSource();

		sDraggedMainView = (MainView) e.getComponent();
		sDragOrigin = e.getDragOrigin();
		e.startDrag(cursor, t, new DragSourceListener() {
			public void dragDropEnd(DragSourceDropEvent dsde) {
				sDraggedMainView = null;
				sDragOrigin = null;
			}

			public void dragEnter(DragSourceDragEvent e) {
			}

			public void dragExit(DragSourceEvent dse) {
			}

			public void dragOver(DragSourceDragEvent dsde) {
			}

			public void dropActionChanged(DragSourceDragEvent dsde) {
				dsde.getDragSourceContext().setCursor(
						getCursorByAction(dsde.getUserAction()));
			}
		});
	}
}
