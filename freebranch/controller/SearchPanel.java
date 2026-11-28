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
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import freebranch.main.FreeBranch;
import freebranch.main.HtmlTools;
import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.ModeController;

/**
 * Panel at the right of the main window listing all nodes of the current map
 * that contain every typed word (in their text, and optionally in their
 * note), including nodes in folded branches. Choosing a result unfolds the
 * path to the node, selects it and scrolls it into view.
 */
public class SearchPanel extends JPanel implements SideBar.Tab {

	private static final int MAX_RESULTS = 500;
	private static final int MAX_TEXT = 90;

	/** One matching node. */
	private static final class Result {
		final MindMapNode node;
		final String text;
		final String path;
		final boolean inNote;

		Result(MindMapNode node, String text, String path, boolean inNote) {
			this.node = node;
			this.text = text;
			this.path = path;
			this.inNote = inNote;
		}
	}

	private final Controller mController;
	private final ShortcutSafeTextField mQuery = new ShortcutSafeTextField();
	private final JCheckBox mInNotes;
	private final JLabel mStatus = new JLabel(" ");
	/** Replace row (hidden until asked for). */
	private final ShortcutSafeTextField mReplace = new ShortcutSafeTextField();
	private final JPanel mReplaceRow = new JPanel(new BorderLayout(6, 0));
	private final DefaultListModel mModel = new DefaultListModel();
	private final JList mList;
	private final Timer mDelay;

	SearchPanel(Controller controller) {
		super(new BorderLayout());
		mController = controller;
		mQuery.putClientProperty("JTextField.placeholderText",
				controller.getResourceString("search_panel_hint"));
		mQuery.putClientProperty("JTextField.showClearButton", Boolean.TRUE);
		mInNotes = new JCheckBox(
				controller.getResourceString("search_panel_in_notes"),
				!"false".equals(controller
						.getProperty(FreeBranch.RESOURCES_SEARCH_IN_NOTES_TOO)));
		mInNotes.setFocusable(false);
		mInNotes.addActionListener(e -> search());

		JPanel top = new JPanel(new BorderLayout(0, 4));
		top.setBorder(BorderFactory.createEmptyBorder(8, 8, 6, 8));
		top.add(mQuery, BorderLayout.NORTH);
		JPanel options = new JPanel(new BorderLayout());
		options.add(mInNotes, BorderLayout.WEST);
		options.add(mStatus, BorderLayout.EAST);
		top.add(options, BorderLayout.SOUTH);

		// find & replace: toggle in the search box, Ctrl+Shift+F
		JButton toggleReplace = new JButton("⇄");
		toggleReplace.putClientProperty("JButton.buttonType", "toolBarButton");
		toggleReplace.setFocusable(false);
		toggleReplace.setToolTipText(controller
				.getResourceString("search_replace_toggle"));
		toggleReplace.addActionListener(e -> showReplace(!mReplaceRow
				.isVisible()));
		mQuery.putClientProperty("JTextField.trailingComponent", toggleReplace);
		mReplace.putClientProperty("JTextField.placeholderText",
				controller.getResourceString("search_replace_with"));
		JButton replaceAll = new JButton(
				controller.getResourceString("search_replace_all"));
		replaceAll.setFocusable(false);
		replaceAll.addActionListener(e -> replaceAll());
		mReplace.addActionListener(e -> replaceAll());
		mReplaceRow.add(mReplace, BorderLayout.CENTER);
		mReplaceRow.add(replaceAll, BorderLayout.EAST);
		mReplaceRow.setVisible(false);
		JPanel queryRows = new JPanel(new BorderLayout(0, 4));
		queryRows.add(mQuery, BorderLayout.NORTH);
		queryRows.add(mReplaceRow, BorderLayout.SOUTH);
		top.remove(mQuery);
		top.add(queryRows, BorderLayout.NORTH);

		add(top, BorderLayout.NORTH);

		mList = new JList(mModel) {
			public boolean getScrollableTracksViewportWidth() {
				return true;
			}
		};
		mList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		mList.setCellRenderer(new ResultRenderer());
		mList.setFocusable(false);
		JScrollPane scroll = new JScrollPane(mList,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		add(scroll, BorderLayout.CENTER);

		mDelay = new Timer(150, e -> search());
		mDelay.setRepeats(false);
		mQuery.getDocument().addDocumentListener(new DocumentListener() {
			public void insertUpdate(DocumentEvent e) {
				mDelay.restart();
			}

			public void removeUpdate(DocumentEvent e) {
				mDelay.restart();
			}

			public void changedUpdate(DocumentEvent e) {
				mDelay.restart();
			}
		});
		// the map may have changed while the panel was not in use
		mQuery.addFocusListener(new FocusAdapter() {
			public void focusGained(FocusEvent e) {
				search();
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
				case KeyEvent.VK_ENTER:
					if (mDelay.isRunning()) {
						mDelay.stop();
						search();
					}
					goTo((Result) mList.getSelectedValue(), true);
					NodeNavigator.keepUnfolded();
					e.consume();
					break;
				case KeyEvent.VK_ESCAPE:
					NodeNavigator.keepUnfolded();
					mController.obtainFocusForSelected();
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
					// double click: continue working on the map
					goTo((Result) mModel.get(index), e.getClickCount() < 2);
					if (e.getClickCount() >= 2) {
						NodeNavigator.keepUnfolded();
						mController.obtainFocusForSelected();
					}
				}
			}
		});
	}

	public void mapChanged(MindMap map) {
		search();
	}

	public void focusTab() {
		mQuery.requestFocusInWindow();
		mQuery.selectAll();
	}

	/** Shows or hides the replace row. */
	void showReplace(boolean show) {
		mReplaceRow.setVisible(show);
		revalidate();
		if (show) {
			SwingUtilities.invokeLater(() -> {
				if (mQuery.getText().trim().isEmpty()) {
					mQuery.requestFocusInWindow();
				} else {
					mReplace.requestFocusInWindow();
					mReplace.selectAll();
				}
			});
		}
	}

	/**
	 * Node text (plain or HTML) with every occurrence of find replaced,
	 * ignoring case. In HTML only the text is searched, not the tags; text
	 * split by a tag (e.g. "te&lt;b&gt;st&lt;/b&gt;") is not matched.
	 */
	public static String replace(String text, String find, String replacement) {
		// escape regex characters one by one (the HTML matcher cannot
		// handle \Q...\E quoting); the replacement is used literally
		StringBuilder literal = new StringBuilder();
		for (char c : find.toCharArray()) {
			if ("\\^$.|?*+()[]{}".indexOf(c) >= 0) {
				literal.append('\\');
			}
			literal.append(c);
		}
		java.util.regex.Pattern pattern = java.util.regex.Pattern.compile(
				"(" + literal + ")", java.util.regex.Pattern.CASE_INSENSITIVE
						| java.util.regex.Pattern.UNICODE_CASE);
		return HtmlTools.getInstance().getReplaceResult(pattern, replacement,
				text);
	}

	/**
	 * Replaces the searched text (as typed, ignoring case) in the text of
	 * every found node. Each change can be undone.
	 */
	private void replaceAll() {
		String find = mQuery.getText().trim();
		ModeController mc = mController.getModeController();
		if (find.isEmpty() || !(mc instanceof freebranch.modes.mindmapmode.MindMapController)
				|| mController.getMap() == null
				|| mController.getMap().isReadOnly()) {
			return;
		}
		freebranch.modes.mindmapmode.MindMapController mmc = (freebranch.modes.mindmapmode.MindMapController) mc;
		List nodes = new ArrayList();
		for (int i = 0; i < mModel.getSize(); i++) {
			nodes.add(((Result) mModel.get(i)).node);
		}
		int changed = 0;
		for (int i = 0; i < nodes.size(); i++) {
			MindMapNode node = (MindMapNode) nodes.get(i);
			String text = node.getText();
			if (text == null) {
				continue;
			}
			String result = replace(text, find, mReplace.getText());
			if (!text.equals(result)) {
				mmc.setNodeText(node, result);
				changed++;
			}
		}
		search();
		mStatus.setText(java.text.MessageFormat.format(
				mController.getResourceString("search_replaced"),
				Integer.valueOf(changed)));
	}

	private void search() {
		mModel.clear();
		MindMap map = mController.getMap();
		String query = mQuery.getText().trim().toLowerCase(Locale.ROOT);
		if (map == null || query.length() == 0) {
			mStatus.setText(" ");
			return;
		}
		String[] words = query.split("\\s+");
		boolean inNotes = mInNotes.isSelected();
		int count = 0;
		LinkedList queue = new LinkedList();
		queue.add(map.getRootNode());
		while (!queue.isEmpty()) {
			MindMapNode node = (MindMapNode) queue.removeFirst();
			for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
				queue.addLast(it.next());
			}
			if (!node.isVisible()) {
				continue; // hidden by the active filter
			}
			String text = node.getPlainTextContent();
			boolean inText = containsAll(text, words);
			boolean inNote = false;
			if (!inText && inNotes && node.getNoteText() != null) {
				inNote = containsAll(HtmlTools.htmlToPlain(node.getNoteText()),
						words);
			}
			if (inText || inNote) {
				count++;
				if (mModel.getSize() < MAX_RESULTS) {
					mModel.addElement(new Result(node, shorten(text),
							pathOf(node), inNote));
				}
			}
		}
		mStatus.setText(count == 0 ? mController
				.getResourceString("search_panel_none") : String.valueOf(count));
		if (!mModel.isEmpty()) {
			mList.setSelectedIndex(0);
		}
	}

	private static boolean containsAll(String text, String[] words) {
		if (text == null) {
			return false;
		}
		String lower = text.toLowerCase(Locale.ROOT);
		for (int i = 0; i < words.length; i++) {
			if (lower.indexOf(words[i]) < 0) {
				return false;
			}
		}
		return true;
	}

	private static String shorten(String text) {
		String oneLine = text == null ? "" : text.replaceAll("\\s+", " ")
				.trim();
		return oneLine.length() <= MAX_TEXT ? oneLine : oneLine.substring(0,
				MAX_TEXT - 1) + "…";
	}

	/** "Root › Parent", without the node itself. */
	private static String pathOf(MindMapNode node) {
		List names = new ArrayList();
		for (MindMapNode n = node.getParentNode(); n != null; n = n
				.getParentNode()) {
			names.add(0, shorten(n.getPlainTextContent()));
		}
		StringBuilder path = new StringBuilder();
		for (int i = 0; i < names.size(); i++) {
			String name = (String) names.get(i);
			if (name.length() > 24) {
				name = name.substring(0, 23) + "…";
			}
			if (i > 0) {
				path.append(" › ");
			}
			path.append(name);
		}
		return path.toString();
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
		goTo((Result) mModel.get(index), true);
	}

	/**
	 * Edit > Find next: shows the next result (after the last one, the
	 * first) and leaves the focus on the map.
	 *
	 * @return false when there are no results.
	 */
	boolean next() {
		int size = mModel.getSize();
		if (size == 0 || mQuery.getText().trim().isEmpty()) {
			return false;
		}
		int index = (mList.getSelectedIndex() + 1) % size;
		mList.setSelectedIndex(index);
		mList.ensureIndexIsVisible(index);
		goTo((Result) mModel.get(index), false);
		NodeNavigator.keepUnfolded();
		mController.obtainFocusForSelected();
		return true;
	}

	/** Unfolds the path to the node, selects it and scrolls to it. */
	private void goTo(Result result, boolean keepFocusHere) {
		if (result == null || !NodeNavigator.reveal(mController, result.node)) {
			return;
		}
		if (keepFocusHere) {
			SwingUtilities.invokeLater(() -> mQuery.requestFocusInWindow());
		}
	}

	/** Node text, with its path below in a lighter color. */
	private static final class ResultRenderer extends JPanel implements
			ListCellRenderer {
		private final JLabel mText = new JLabel();
		private final JLabel mPath = new JLabel();

		ResultRenderer() {
			super(new BorderLayout(0, 1));
			setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
			mText.setMinimumSize(new Dimension(0, 0));
			mPath.setMinimumSize(new Dimension(0, 0));
			mPath.setFont(mPath.getFont().deriveFont(
					mPath.getFont().getSize2D() - 1f));
			add(mText, BorderLayout.NORTH);
			add(mPath, BorderLayout.SOUTH);
		}

		public Component getListCellRendererComponent(JList list,
				Object value, int index, boolean isSelected,
				boolean cellHasFocus) {
			Result result = (Result) value;
			mText.setText(result.inNote ? result.text + "  ✎" : result.text);
			mPath.setText(result.path.length() == 0 ? " " : result.path);
			Color fg = isSelected ? list.getSelectionForeground() : list
					.getForeground();
			Color dim = UIManager.getColor("Label.disabledForeground");
			mText.setForeground(fg);
			mPath.setForeground(isSelected || dim == null ? fg : dim);
			setBackground(isSelected ? list.getSelectionBackground() : list
					.getBackground());
			return this;
		}
	}
}
