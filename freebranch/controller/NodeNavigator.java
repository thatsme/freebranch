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

package freebranch.controller;

import java.util.ArrayList;
import java.util.List;

import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.ModeController;

/** Shows a node of the current map: unfolds its branch, selects, centers. */
final class NodeNavigator {

	private NodeNavigator() {
	}

	/** @return the node and its ancestors, root first. */
	static List pathFromRoot(MindMapNode node) {
		List path = new ArrayList();
		for (MindMapNode n = node; n != null; n = n.getParentNode()) {
			path.add(0, n);
		}
		return path;
	}

	/** False if the node was deleted or belongs to another map. */
	static boolean isInCurrentMap(Controller controller, MindMapNode node) {
		MindMap map = controller.getMap();
		if (map == null || node == null) {
			return false;
		}
		MindMapNode n = node;
		while (n.getParentNode() != null) {
			MindMapNode parent = n.getParentNode();
			if (parent.getChildPosition(n) < 0) {
				return false;
			}
			n = parent;
		}
		return n == map.getRootNode();
	}

	/** Branches unfolded only to show the previous node (fold back later). */
	private static final List sUnfoldedForLastReveal = new ArrayList();

	/**
	 * Shows the node. Branches that were unfolded only to show the previously
	 * revealed node are folded again, unless the new node needs them, so
	 * browsing results does not leave the map unfolded everywhere.
	 *
	 * @return true if the node was shown.
	 */
	static boolean reveal(Controller controller, MindMapNode node) {
		ModeController modeController = controller.getModeController();
		if (modeController == null || !isInCurrentMap(controller, node)) {
			return false;
		}
		List path = pathFromRoot(node);
		// fold back what the last reveal opened and this one does not need
		for (int i = sUnfoldedForLastReveal.size() - 1; i >= 0; i--) {
			MindMapNode earlier = (MindMapNode) sUnfoldedForLastReveal.get(i);
			if (!path.contains(earlier) && !earlier.isFolded()
					&& isInCurrentMap(controller, earlier)) {
				modeController.setFolded(earlier, true);
			}
		}
		List keep = new ArrayList();
		for (int i = 0; i < sUnfoldedForLastReveal.size(); i++) {
			if (path.contains(sUnfoldedForLastReveal.get(i))) {
				keep.add(sUnfoldedForLastReveal.get(i));
			}
		}
		sUnfoldedForLastReveal.clear();
		sUnfoldedForLastReveal.addAll(keep);
		for (int i = 0; i < path.size() - 1; i++) {
			MindMapNode ancestor = (MindMapNode) path.get(i);
			if (ancestor.isFolded()) {
				modeController.setFolded(ancestor, false);
				sUnfoldedForLastReveal.add(ancestor);
			}
		}
		modeController.centerNode(node);
		return true;
	}

	/** Keeps the branches unfolded by the last reveal (e.g. user went there). */
	static void keepUnfolded() {
		sUnfoldedForLastReveal.clear();
	}
}
