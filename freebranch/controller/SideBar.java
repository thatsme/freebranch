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
import java.awt.Container;
import java.awt.Dimension;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import freebranch.modes.MindMap;
import freebranch.modes.Mode;
import freebranch.view.MapModule;

/**
 * Panel at the right of the main window with tabs (outline, search,
 * properties, tasks). Shown on
 * demand; the tabs are told when another map becomes current.
 */
public class SideBar extends JPanel {

	/** A tab of the side bar. */
	public interface Tab {
		/** Called when the tab is shown or another map becomes current. */
		void mapChanged(MindMap map);

		/** Puts the keyboard focus into the tab. */
		void focusTab();
	}

	/** Shows the given tab, or hides the side bar if it already has focus. */
	public static class ToggleAction extends AbstractAction {
		private final Controller mController;
		private final String mTab;

		public ToggleAction(Controller controller, String tab, String nameKey) {
			super(controller.getResourceString(nameKey));
			mController = controller;
			mTab = tab;
		}

		public void actionPerformed(ActionEvent e) {
			mController.getSideBar().toggle(mTab);
		}
	}

	public static final String OUTLINE = "outline";
	public static final String SEARCH = "search";
	public static final String PROPERTIES = "properties";
	public static final String TASKS = "tasks";

	private final Controller mController;
	private final JTabbedPane mTabs = new JTabbedPane();
	private final OutlinePanel mOutline;
	private final SearchPanel mSearch;
	private final PropertiesPanel mProperties;
	private final TasksPanel mTasks;

	SideBar(Controller controller) {
		super(new BorderLayout());
		mController = controller;
		setPreferredSize(new Dimension(320, 100));
		Color line = UIManager.getColor("Component.borderColor");
		setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0,
				line != null ? line : Color.GRAY));

		mOutline = new OutlinePanel(controller);
		mSearch = new SearchPanel(controller);
		mProperties = new PropertiesPanel(controller);
		mTasks = new TasksPanel(controller);
		mTabs.addTab(controller.getResourceString("outline_panel"), mOutline);
		mTabs.addTab(controller.getResourceString("search_tab"), mSearch);
		mTabs.addTab(controller.getResourceString("properties_panel"),
				mProperties);
		mTabs.addTab(controller.getResourceString("tasks_panel"), mTasks);
		mTabs.addChangeListener(e -> {
			Tab tab = (Tab) mTabs.getSelectedComponent();
			if (tab != null && isShowing()) {
				tab.mapChanged(mController.getMap());
				tab.focusTab();
			}
		});

		JButton close = new JButton("✕");
		close.putClientProperty("JButton.buttonType", "toolBarButton");
		close.setFocusable(false);
		close.addActionListener(e -> hideBar());
		mTabs.putClientProperty("JTabbedPane.trailingComponent", close);
		mTabs.putClientProperty("JTabbedPane.tabType", "underlined");
		add(mTabs, BorderLayout.CENTER);

		controller.getMapModuleManager().addListener(
				new MapModuleManager.MapModuleChangeObserver() {
					public boolean isMapModuleChangeAllowed(
							MapModule oldMapModule, Mode oldMode,
							MapModule newMapModule, Mode newMode) {
						return true;
					}

					public void beforeMapModuleChange(MapModule oldMapModule,
							Mode oldMode, MapModule newMapModule, Mode newMode) {
					}

					public void afterMapClose(MapModule oldMapModule,
							Mode oldMode) {
						notifyMapChanged();
					}

					public void afterMapModuleChange(MapModule oldMapModule,
							Mode oldMode, MapModule newMapModule, Mode newMode) {
						notifyMapChanged();
					}

					public void numberOfOpenMapInformation(int number,
							int pIndex) {
					}
				});
	}

	private void notifyMapChanged() {
		if (getParent() == null) {
			return;
		}
		MindMap map = mController.getMap();
		mOutline.mapChanged(map);
		mSearch.mapChanged(map);
		mProperties.mapChanged(map);
		mTasks.mapChanged(map);
	}

	private Component tabFor(String name) {
		if (PROPERTIES.equals(name)) {
			return mProperties;
		}
		if (TASKS.equals(name)) {
			return mTasks;
		}
		return SEARCH.equals(name) ? mSearch : mOutline;
	}

	void toggle(String name) {
		Component tab = tabFor(name);
		boolean focused = SwingUtilities.isDescendingFrom(KeyboardFocusManager
				.getCurrentKeyboardFocusManager().getFocusOwner(), tab);
		if (getParent() != null && mTabs.getSelectedComponent() == tab
				&& focused) {
			hideBar();
			return;
		}
		show(name);
	}

	/**
	 * Edit > Find next: the next result of the Search tab, or the Search tab
	 * itself when nothing has been searched yet.
	 */
	public void findNext() {
		if (getParent() == null || !mSearch.next()) {
			show(SEARCH);
		}
	}

	/** Shows the Search tab with its replace row. */
	public void showReplace() {
		show(SEARCH);
		mSearch.showReplace(true);
	}

	/** Shows the side bar with the given tab (never hides it). */
	public void show(String name) {
		final Component tab = tabFor(name);
		if (getParent() == null) {
			Container content = mController.getFrame().getContentPane();
			content.add(this, BorderLayout.EAST);
			content.validate();
		}
		mTabs.setSelectedComponent(tab);
		((Tab) tab).mapChanged(mController.getMap());
		SwingUtilities.invokeLater(() -> ((Tab) tab).focusTab());
	}

	void hideBar() {
		Container parent = getParent();
		if (parent != null) {
			parent.remove(this);
			parent.validate();
			parent.repaint();
		}
		mController.obtainFocusForSelected();
	}
}
