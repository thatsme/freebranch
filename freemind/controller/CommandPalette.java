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

package freemind.controller;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Searchable list of all menu commands (Help > Command palette, Ctrl+Shift+P
 * by default). Commands are read from the live menu bar each time, so the
 * list always matches the current mode and installed plugins; choosing one
 * clicks the real menu item.
 */
public class CommandPalette {

	/** One enabled menu item with its menu path. */
	private static final class Entry {
		final JMenuItem item;
		final String name;
		final String path;
		final String searchText;

		Entry(JMenuItem item, String name, String path) {
			this.item = item;
			this.name = name;
			this.path = path;
			this.searchText = (path + " " + name).toLowerCase(Locale.ROOT);
		}
	}

	/** Action that opens the palette. */
	public static class OpenAction extends AbstractAction {
		private final Controller mController;

		public OpenAction(Controller controller) {
			super(controller.getResourceString("command_palette"));
			mController = controller;
		}

		public void actionPerformed(ActionEvent e) {
			new CommandPalette(mController).show();
		}
	}

	private final Controller mController;
	private final List mEntries = new ArrayList();
	private final DefaultListModel mModel = new DefaultListModel();
	private JLayeredPane mLayers;
	private JPanel mPanel;
	private JTextField mQuery;
	private JList mList;

	CommandPalette(Controller controller) {
		mController = controller;
	}

	void show() {
		JMenuBar menuBar = mController.getFrame().getFreeMindMenuBar();
		collect(menuBar);
		JRootPane rootPane = SwingUtilities.getRootPane(menuBar);
		if (rootPane == null) {
			return;
		}
		mLayers = rootPane.getLayeredPane();

		mQuery = new JTextField() {
			/*
			 * FreeMind binds plain keys window-wide (e.g. F/E/S/D move the
			 * selection, Delete removes nodes). Keys without Ctrl/Alt/Meta
			 * that the field itself does not use must not reach those
			 * bindings while typing here.
			 */
			protected boolean processKeyBinding(KeyStroke ks, KeyEvent e,
					int condition, boolean pressed) {
				boolean handled = super.processKeyBinding(ks, e, condition,
						pressed);
				int commandModifiers = InputEvent.CTRL_DOWN_MASK
						| InputEvent.ALT_DOWN_MASK | InputEvent.META_DOWN_MASK;
				if (!handled && condition == WHEN_FOCUSED
						&& (e.getModifiersEx() & commandModifiers) == 0) {
					return true;
				}
				return handled;
			}
		};
		mQuery.putClientProperty("JTextField.placeholderText",
				mController.getResourceString("command_palette_hint"));
		mQuery.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
		mQuery.setFont(mQuery.getFont().deriveFont(
				mQuery.getFont().getSize2D() + 2f));

		mList = new JList(mModel) {
			// rows as wide as the window, so shortcuts stay visible
			public boolean getScrollableTracksViewportWidth() {
				return true;
			}
		};
		mList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		mList.setCellRenderer(new EntryRenderer());
		mList.setFocusable(false);

		mPanel = new JPanel(new BorderLayout());
		mPanel.setBorder(BorderFactory.createLineBorder(UIManager
				.getColor("Component.borderColor") != null ? UIManager
				.getColor("Component.borderColor") : Color.GRAY));
		mPanel.add(mQuery, BorderLayout.NORTH);
		JScrollPane scroll = new JScrollPane(mList,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		mPanel.add(scroll, BorderLayout.CENTER);

		mQuery.getDocument().addDocumentListener(new DocumentListener() {
			public void insertUpdate(DocumentEvent e) {
				filter();
			}

			public void removeUpdate(DocumentEvent e) {
				filter();
			}

			public void changedUpdate(DocumentEvent e) {
				filter();
			}
		});
		mQuery.addKeyListener(new KeyAdapter() {
			public void keyPressed(KeyEvent e) {
				switch (e.getKeyCode()) {
				case KeyEvent.VK_DOWN:
					move(1);
					e.consume();
					break;
				case KeyEvent.VK_UP:
					move(-1);
					e.consume();
					break;
				case KeyEvent.VK_PAGE_DOWN:
					move(10);
					e.consume();
					break;
				case KeyEvent.VK_PAGE_UP:
					move(-10);
					e.consume();
					break;
				case KeyEvent.VK_ENTER:
					runSelected();
					e.consume();
					break;
				case KeyEvent.VK_ESCAPE:
					close();
					e.consume();
					break;
				default:
				}
			}
		});
		mList.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent e) {
				int index = mList.locationToIndex(e.getPoint());
				if (index >= 0) {
					mList.setSelectedIndex(index);
					runSelected();
				}
			}
		});
		// clicking elsewhere (e.g. on the map) closes the palette; the list
		// is not focusable, so clicking an entry keeps the focus here
		mQuery.addFocusListener(new FocusAdapter() {
			public void focusLost(FocusEvent e) {
				if (!e.isTemporary()) {
					close();
				}
			}
		});

		filter();
		int width = Math.min(620, Math.max(300, mLayers.getWidth() - 40));
		int height = Math.min(420, Math.max(200, mLayers.getHeight() - 120));
		mPanel.setBounds((mLayers.getWidth() - width) / 2, 80, width, height);
		mLayers.add(mPanel, JLayeredPane.POPUP_LAYER);
		mLayers.revalidate();
		mLayers.repaint();
		// after the menu shortcut that opened us has been fully processed
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				if (mPanel != null) {
					mQuery.requestFocusInWindow();
				}
			}
		});
	}

	private void collect(JMenuBar menuBar) {
		mEntries.clear();
		for (int i = 0; i < menuBar.getMenuCount(); i++) {
			JMenu menu = menuBar.getMenu(i);
			if (menu != null) {
				collect(menu, clean(menu.getText()));
			}
		}
	}

	private void collect(JMenu menu, String path) {
		Component[] children = menu.getMenuComponents();
		for (int i = 0; i < children.length; i++) {
			if (children[i] instanceof JMenu) {
				JMenu sub = (JMenu) children[i];
				collect(sub, path + " › " + clean(sub.getText()));
			} else if (children[i] instanceof JMenuItem) {
				JMenuItem item = (JMenuItem) children[i];
				String name = clean(item.getText());
				if (item.isEnabled() && item.isVisible() && name.length() > 0) {
					mEntries.add(new Entry(item, name, path));
				}
			}
		}
	}

	private static String clean(String text) {
		if (text == null) {
			return "";
		}
		return text.replaceAll("<[^>]*>", "").replace("&", "").trim();
	}

	private void filter() {
		String query = mQuery.getText().trim().toLowerCase(Locale.ROOT);
		final String[] words = query.length() == 0 ? new String[0] : query
				.split("\\s+");
		List matches = new ArrayList();
		for (int i = 0; i < mEntries.size(); i++) {
			Entry entry = (Entry) mEntries.get(i);
			boolean all = true;
			for (int w = 0; w < words.length && all; w++) {
				all = entry.searchText.indexOf(words[w]) >= 0;
			}
			if (all) {
				matches.add(entry);
			}
		}
		if (words.length > 0) {
			final String first = words[0];
			Collections.sort(matches, new Comparator() {
				public int compare(Object a, Object b) {
					int ra = rank((Entry) a, first);
					int rb = rank((Entry) b, first);
					if (ra != rb) {
						return ra - rb;
					}
					return ((Entry) a).name.length() - ((Entry) b).name.length();
				}
			});
		}
		mModel.clear();
		for (int i = 0; i < matches.size(); i++) {
			mModel.addElement(matches.get(i));
		}
		if (!mModel.isEmpty()) {
			mList.setSelectedIndex(0);
			mList.ensureIndexIsVisible(0);
		}
	}

	/** Lower is better: name starts with the word, a word in the name, ... */
	private static int rank(Entry entry, String word) {
		String name = entry.name.toLowerCase(Locale.ROOT);
		if (name.startsWith(word)) {
			return 0;
		}
		if (name.indexOf(" " + word) >= 0) {
			return 1;
		}
		if (name.indexOf(word) >= 0) {
			return 2;
		}
		return 3;
	}

	private void move(int delta) {
		int size = mModel.getSize();
		if (size == 0) {
			return;
		}
		int index = Math.max(0, Math.min(size - 1, mList.getSelectedIndex()
				+ delta));
		mList.setSelectedIndex(index);
		mList.ensureIndexIsVisible(index);
	}

	private void runSelected() {
		final Entry entry = (Entry) mList.getSelectedValue();
		close();
		if (entry != null) {
			// after the palette is gone, so the command sees the map focused
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					entry.item.doClick(0);
				}
			});
		}
	}

	private void close() {
		if (mPanel != null && mLayers != null) {
			JPanel panel = mPanel;
			mPanel = null;
			mLayers.remove(panel);
			mLayers.repaint(panel.getBounds());
			mController.obtainFocusForSelected();
		}
	}

	private static String describe(KeyStroke stroke) {
		if (stroke == null) {
			return "";
		}
		String modifiers = KeyEvent.getModifiersExText(stroke.getModifiers());
		String key = KeyEvent.getKeyText(stroke.getKeyCode());
		return modifiers.length() > 0 ? modifiers + "+" + key : key;
	}

	/** Icon and name, menu path in a lighter color, shortcut on the right. */
	private static final class EntryRenderer extends JPanel implements
			ListCellRenderer {
		private final JLabel mName = new JLabel();
		{
			// let long names shrink instead of pushing the shortcut out
			mName.setMinimumSize(new Dimension(0, 0));
		}
		private final JLabel mShortcut = new JLabel();

		EntryRenderer() {
			super(new BorderLayout(12, 0));
			setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
			add(mName, BorderLayout.CENTER);
			add(mShortcut, BorderLayout.EAST);
		}

		public Component getListCellRendererComponent(JList list,
				Object value, int index, boolean isSelected,
				boolean cellHasFocus) {
			Entry entry = (Entry) value;
			Color fg = isSelected ? list.getSelectionForeground() : list
					.getForeground();
			Color dim = UIManager.getColor("Label.disabledForeground");
			String dimHex = dim == null || isSelected ? null : String.format(
					"#%02x%02x%02x", dim.getRed(), dim.getGreen(),
					dim.getBlue());
			String path = dimHex == null ? entry.path : "<font color='"
					+ dimHex + "'>" + escape(entry.path) + "</font>";
			mName.setText("<html>" + escape(entry.name) + "&nbsp;&nbsp;"
					+ (dimHex == null ? escape(path) : path) + "</html>");
			mName.setIcon(entry.item.getIcon());
			mName.setForeground(fg);
			mShortcut.setText(describe(entry.item.getAccelerator()));
			mShortcut.setForeground(fg);
			setBackground(isSelected ? list.getSelectionBackground() : list
					.getBackground());
			return this;
		}

		private static String escape(String s) {
			return s.replace("&", "&amp;").replace("<", "&lt;");
		}
	}
}
