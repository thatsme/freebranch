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

import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;

import freebranch.main.FreeBranchMain;

/**
 * The node icons as a floating palette window instead of a column at the
 * left of the main window.
 * <p>
 * This component itself has no size. The controller adds it where the left
 * toolbar goes and calls setVisible() to show or hide the left toolbar; this
 * component forwards that to the palette window. The window belongs to the
 * main window (stays above it, minimizes with it), never takes the keyboard
 * focus away from the map, and remembers its bounds.
 */
class FloatingIconPalette extends JComponent {

	static final String PROPERTY_MODE = "icon_palette";
	private static final String PROPERTY_BOUNDS = "icon_palette_bounds";
	private static final int BUTTON_SIZE = 30;

	private final FreeBranchMain mFrame;
	private final JPanel mGrid = new JPanel();
	private final List mActions = new ArrayList();
	private JDialog mDialog;
	private int mColumns = 5;

	FloatingIconPalette(FreeBranchMain frame) {
		mFrame = frame;
		mGrid.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
		setPreferredSize(new Dimension(0, 0));
		setMinimumSize(new Dimension(0, 0));
	}

	/** True if the palette should float (default), false for the column. */
	static boolean isFloating(FreeBranchMain frame) {
		return !"docked".equals(frame.getProperty(PROPERTY_MODE));
	}

	void setActions(List actions) {
		mActions.clear();
		mActions.addAll(actions);
		rebuildGrid();
	}

	public void setVisible(boolean visible) {
		super.setVisible(visible);
		if (visible) {
			showWhenPossible();
		} else if (mDialog != null) {
			mDialog.setVisible(false);
		}
	}

	public void addNotify() {
		super.addNotify();
		if (isVisible()) {
			showWhenPossible();
		}
	}

	public void removeNotify() {
		// e.g. switching to another mode: the palette goes with the toolbar
		if (mDialog != null) {
			mDialog.setVisible(false);
		}
		super.removeNotify();
	}

	private void showWhenPossible() {
		final Window owner = SwingUtilities.getWindowAncestor(this);
		if (owner == null) {
			return;
		}
		if (owner.isShowing()) {
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					if (isVisible() && isDisplayable()) {
						getDialog(owner).setVisible(true);
					}
				}
			});
		} else {
			owner.addWindowListener(new WindowAdapter() {
				public void windowOpened(WindowEvent e) {
					owner.removeWindowListener(this);
					showWhenPossible();
				}
			});
		}
	}

	private JDialog getDialog(Window owner) {
		if (mDialog != null) {
			return mDialog;
		}
		mDialog = new JDialog(owner, mFrame.getResourceString("icon_palette_title"));
		mDialog.setType(Window.Type.UTILITY);
		// clicks work, but the map keeps the keyboard focus
		mDialog.setFocusableWindowState(false);
		mDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
		mDialog.addWindowListener(new WindowAdapter() {
			public void windowClosing(WindowEvent e) {
				// closing the window is the same as View > Toggle left toolbar
				mFrame.getController().setLeftToolbarVisible(false);
			}
		});
		final JScrollPane scroll = new JScrollPane(mGrid,
				ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
				ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.getVerticalScrollBar().setUnitIncrement(BUTTON_SIZE);
		scroll.getViewport().addComponentListener(new ComponentAdapter() {
			public void componentResized(ComponentEvent e) {
				int columns = Math.max(1, (scroll.getViewport().getWidth() - 8)
						/ BUTTON_SIZE);
				if (columns != mColumns) {
					mColumns = columns;
					rebuildGrid();
				}
			}
		});
		mDialog.getContentPane().add(scroll);
		mDialog.setBounds(initialBounds(owner));
		mDialog.addComponentListener(new ComponentAdapter() {
			public void componentMoved(ComponentEvent e) {
				storeBounds();
			}

			public void componentResized(ComponentEvent e) {
				storeBounds();
			}
		});
		return mDialog;
	}

	private void rebuildGrid() {
		mGrid.removeAll();
		mGrid.setLayout(new GridLayout(0, mColumns, 2, 2));
		for (int i = 0; i < mActions.size(); i++) {
			Action action = (Action) mActions.get(i);
			JButton button = new JButton(action);
			button.setHideActionText(true);
			button.setFocusable(false);
			button.setToolTipText((String) action.getValue(Action.NAME));
			button.putClientProperty("JButton.buttonType", "toolBarButton");
			button.setPreferredSize(new Dimension(BUTTON_SIZE - 2,
					BUTTON_SIZE - 2));
			mGrid.add(button);
		}
		mGrid.revalidate();
		mGrid.repaint();
	}

	private Rectangle initialBounds(Window owner) {
		String stored = mFrame.getProperty(PROPERTY_BOUNDS);
		if (stored != null) {
			try {
				String[] parts = stored.split(",");
				Rectangle bounds = new Rectangle(Integer.parseInt(parts[0]
						.trim()), Integer.parseInt(parts[1].trim()),
						Integer.parseInt(parts[2].trim()),
						Integer.parseInt(parts[3].trim()));
				if (bounds.width > 40 && bounds.height > 40) {
					return bounds;
				}
			} catch (RuntimeException e) {
				// fall through to the default position
			}
		}
		// default: near the top left of the main window, below the toolbar
		int width = mColumns * BUTTON_SIZE + 30;
		return new Rectangle(owner.getX() + 16, owner.getY() + 110, width, 380);
	}

	private void storeBounds() {
		if (mDialog == null || !mDialog.isShowing()) {
			return;
		}
		Rectangle b = mDialog.getBounds();
		mFrame.setProperty(PROPERTY_BOUNDS, b.x + "," + b.y + "," + b.width
				+ "," + b.height);
	}
}
