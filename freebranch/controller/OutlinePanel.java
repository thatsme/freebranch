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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;

import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.ModeController;
import freebranch.view.mindmapview.NodeView;

/**
 * The current map as a tree. Its expanded/collapsed state is independent of
 * folding in the map. Selecting a node here shows it in the map; selecting a
 * node in the map selects it here. Edits in the map appear immediately, as
 * the tree uses the map itself as its model.
 */
public class OutlinePanel extends JPanel implements SideBar.Tab {

	private static final int MAX_TEXT = 70;

	private final Controller mController;
	private final JTree mTree;
	private MindMap mMap;
	private ModeController mListenedController;
	/** True while the tree selection follows the map, to avoid a loop. */
	private boolean mFollowingMap;

	private final ModeController.NodeSelectionListener mMapSelection = new ModeController.NodeSelectionListener() {
		public void onUpdateNodeHook(MindMapNode node) {
		}

		public void onFocusNode(NodeView node) {
			if (node != null && isShowing()) {
				selectInTree(node.getModel());
			}
		}

		public void onLostFocusNode(NodeView node) {
		}

		public void onSaveNode(MindMapNode node) {
		}

		public void onSelectionChange(NodeView pNode, boolean pIsSelected) {
		}
	};

	OutlinePanel(Controller controller) {
		super(new BorderLayout());
		mController = controller;
		mTree = new JTree(new DefaultTreeModel(null)) {
			/* keep plain keys (type-ahead) away from the map's shortcuts */
			protected boolean processKeyBinding(KeyStroke ks, KeyEvent e,
					int condition, boolean pressed) {
				boolean handled = super.processKeyBinding(ks, e, condition,
						pressed);
				int command = InputEvent.CTRL_DOWN_MASK
						| InputEvent.ALT_DOWN_MASK | InputEvent.META_DOWN_MASK;
				if (!handled && condition == WHEN_FOCUSED
						&& (e.getModifiersEx() & command) == 0) {
					return true;
				}
				return handled;
			}

			public String convertValueToText(Object value, boolean selected,
					boolean expanded, boolean leaf, int row, boolean hasFocus) {
				return value instanceof MindMapNode ? shorten(((MindMapNode) value)
						.getPlainTextContent()) : String.valueOf(value);
			}
		};
		mTree.setRootVisible(true);
		mTree.setShowsRootHandles(true);
		mTree.getSelectionModel().setSelectionMode(
				TreeSelectionModel.SINGLE_TREE_SELECTION);
		mTree.setCellRenderer(new BranchColorRenderer());
		mTree.putClientProperty("JTree.lineStyle", "None");
		mTree.addTreeSelectionListener(e -> {
			if (!mFollowingMap && mTree.isFocusOwner()) {
				showSelectedInMap();
			}
		});
		mTree.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent e) {
				if (mTree.getPathForLocation(e.getX(), e.getY()) != null) {
					showSelectedInMap();
					if (e.getClickCount() >= 2) {
						NodeNavigator.keepUnfolded();
						mController.obtainFocusForSelected();
					}
				}
			}
		});
		mTree.addKeyListener(new KeyAdapter() {
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_ENTER
						|| e.getKeyCode() == KeyEvent.VK_ESCAPE) {
					showSelectedInMap();
					NodeNavigator.keepUnfolded();
					mController.obtainFocusForSelected();
					e.consume();
				}
			}
		});
		JScrollPane scroll = new JScrollPane(mTree);
		scroll.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 0));
		add(scroll, BorderLayout.CENTER);
	}

	public void mapChanged(MindMap map) {
		ModeController modeController = mController.getModeController();
		if (mListenedController != modeController) {
			if (mListenedController != null) {
				mListenedController
						.deregisterNodeSelectionListener(mMapSelection);
			}
			mListenedController = modeController;
			if (modeController != null) {
				modeController.registerNodeSelectionListener(mMapSelection,
						false);
			}
		}
		if (map != mMap) {
			mMap = map;
			mTree.setModel(map != null ? map : new DefaultTreeModel(null));
			if (map != null) {
				// first two levels open, like a table of contents
				mTree.expandRow(0);
				for (int row = mTree.getRowCount() - 1; row > 0; row--) {
					mTree.expandRow(row);
				}
			}
		}
		if (modeController != null && modeController.getSelected() != null) {
			selectInTree(modeController.getSelected());
		}
	}

	public void focusTab() {
		mTree.requestFocusInWindow();
	}

	private void selectInTree(MindMapNode node) {
		if (mMap == null || !NodeNavigator.isInCurrentMap(mController, node)) {
			return;
		}
		List path = NodeNavigator.pathFromRoot(node);
		TreePath treePath = new TreePath(path.toArray());
		mFollowingMap = true;
		try {
			mTree.setSelectionPath(treePath);
			mTree.scrollPathToVisible(treePath);
		} finally {
			mFollowingMap = false;
		}
	}

	private void showSelectedInMap() {
		TreePath path = mTree.getSelectionPath();
		if (path != null && path.getLastPathComponent() instanceof MindMapNode) {
			NodeNavigator.reveal(mController,
					(MindMapNode) path.getLastPathComponent());
		}
	}

	private static String shorten(String text) {
		String oneLine = text == null ? "" : text.replaceAll("\\s+", " ")
				.trim();
		return oneLine.length() <= MAX_TEXT ? oneLine : oneLine.substring(0,
				MAX_TEXT - 1) + "…";
	}

	/** Each node gets a small dot in its branch (edge) color. */
	private static final class BranchColorRenderer extends
			DefaultTreeCellRenderer {
		private Color mDot;

		private final Icon mDotIcon = new Icon() {
			public void paintIcon(Component c, Graphics g, int x, int y) {
				Graphics2D g2 = (Graphics2D) g.create();
				g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
						RenderingHints.VALUE_ANTIALIAS_ON);
				g2.setColor(mDot);
				g2.fillOval(x + 1, y + 3, 8, 8);
				g2.dispose();
			}

			public int getIconWidth() {
				return 10;
			}

			public int getIconHeight() {
				return 14;
			}
		};

		public Component getTreeCellRendererComponent(JTree tree,
				Object value, boolean selected, boolean expanded,
				boolean leaf, int row, boolean hasFocus) {
			super.getTreeCellRendererComponent(tree, value, selected,
					expanded, leaf, row, hasFocus);
			if (value instanceof MindMapNode) {
				mDot = ((MindMapNode) value).getEdge().getColor();
				setIcon(mDotIcon);
			}
			return this;
		}
	}
}
