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

package freebranch.modes.mindmapmode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;
import java.util.WeakHashMap;

import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;

/**
 * The encrypted nodes of a map as a whole (an encrypted map is a map whose
 * root node is encrypted), and whether a map is currently shared on the
 * network. A shared map with encrypted nodes works only while every copy has
 * them unlocked with the same password, so locking or adding encrypted nodes
 * is refused during a session.
 */
public final class EncryptedNodes {

	private static final Set<MindMap> SHARED = Collections
			.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

	private EncryptedNodes() {
	}

	/** Marks a map as shared on the network (or no longer shared). */
	public static void setShared(MindMap map, boolean shared) {
		if (map == null) {
			return;
		}
		if (shared) {
			SHARED.add(map);
		} else {
			SHARED.remove(map);
		}
	}

	/** True while the map is shared on the network. */
	public static boolean isShared(MindMap map) {
		return map != null && SHARED.contains(map);
	}

	/**
	 * The encrypted nodes that can be reached from the node (itself
	 * included), in map order. The inside of locked nodes is not visible.
	 */
	public static List<EncryptedMindMapNode> find(MindMapNode node) {
		List<EncryptedMindMapNode> found = new ArrayList<>();
		collect(node, found);
		return found;
	}

	private static void collect(MindMapNode node,
			List<EncryptedMindMapNode> found) {
		if (node instanceof EncryptedMindMapNode) {
			found.add((EncryptedMindMapNode) node);
		}
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			collect((MindMapNode) it.next(), found);
		}
	}

	/** True if an encrypted node below (or at) the node is locked. */
	public static boolean anyLocked(MindMapNode node) {
		for (EncryptedMindMapNode e : find(node)) {
			if (!e.isAccessible()) {
				return true;
			}
		}
		return false;
	}

	/** True if every encrypted node below (or at) the node has this password. */
	public static boolean allAccept(MindMapNode node, StringBuffer password) {
		for (EncryptedMindMapNode e : find(node)) {
			if (!e.checkPassword(password)) {
				return false;
			}
		}
		return true;
	}

	/**
	 * Unlocks every encrypted node below (or at) the node with the password,
	 * also those that appear inside unlocked ones.
	 *
	 * @return false if a node does not open with this password (the nodes
	 *         unlocked before stay unlocked).
	 */
	public static boolean unlockAll(MindMapController controller,
			MindMapNode node, StringBuffer password) {
		while (true) {
			EncryptedMindMapNode locked = null;
			for (EncryptedMindMapNode e : find(node)) {
				if (!e.isAccessible()) {
					locked = e;
					break;
				}
			}
			if (locked == null) {
				return true;
			}
			// decrypt() reports a correct password even when the content
			// cannot be read; the node then stays locked
			if (!locked.decrypt(password) || !locked.isAccessible()) {
				return false;
			}
			if (controller != null) {
				controller.nodeStructureChanged(locked);
			}
		}
	}
}
