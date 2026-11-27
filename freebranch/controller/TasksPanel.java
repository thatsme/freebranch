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
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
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
import javax.swing.event.TableModelListener;
import javax.swing.event.TreeModelEvent;
import javax.swing.event.TreeModelListener;
import javax.swing.tree.TreeModel;

import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.attributes.AttributeRegistry;
import freebranch.modes.attributes.AttributeRegistryElement;
import freebranch.modes.attributes.NodeAttributeTableModel;
import freebranch.modes.attributes.PropertyType;
import freebranch.modes.mindmapmode.attributeactors.AttributesListener;

/**
 * Side bar tab with the tasks of the map: nodes with a due date (a date
 * property) or a status. They are grouped by due date (overdue, today, next
 * seven days, later, no date). The check box marks a task done: it sets the
 * node's done property, or its status to a "done" value. A click shows the
 * node on the map.
 */
public class TasksPanel extends JPanel implements SideBar.Tab {

	/** Property names taken as the status of a task. */
	private static final Set<String> STATUS_NAMES = words("status", "state",
			"stato", "stage", "estado", "état", "etat", "zustand", "statut");
	/** Yes/no property names that mark a task done. */
	private static final Set<String> DONE_NAMES = words("done", "completed",
			"complete", "finished", "fatto", "completato", "erledigt",
			"fertig", "terminé", "fait", "hecho", "terminado");
	/** Status values that mean done. */
	private static final Set<String> DONE_VALUES = words("done", "closed",
			"completed", "complete", "finished", "resolved", "cancelled",
			"canceled", "fatto", "completato", "chiuso", "concluso",
			"erledigt", "fertig", "abgeschlossen", "terminé", "fait", "fermé",
			"hecho", "terminado", "cerrado");
	/** Date property names preferred as the due date. */
	private static final String[] DUE_HINTS = { "due", "deadline", "scad",
			"fällig", "faellig", "échéance", "echeance", "vencim", "end",
			"fine", "ende", "fin" };

	private static Set<String> words(String... w) {
		return new HashSet<>(Arrays.asList(w));
	}

	/** A task: a node with its due date and state. */
	private static final class Task {
		MindMapNode node;
		String text;
		String parent;
		LocalDate due;
		/** Reminder (alarm) of the node, or null. */
		java.time.LocalDateTime reminder;
		String status;
		boolean done;
		int order;

		/** The date that decides the group: the reminder if it is earlier. */
		LocalDate when() {
			if (reminder != null
					&& (due == null || reminder.toLocalDate().isBefore(due))) {
				return reminder.toLocalDate();
			}
			return due;
		}
	}

	private final Controller mController;
	private final DefaultListModel<Object> mModel = new DefaultListModel<>();
	private final JList<Object> mList;
	private final JCheckBox mShowDone;
	private final JLabel mStatus = new JLabel();
	private final Timer mRefresh;
	private MindMap mMap;
	private final List<NodeAttributeTableModel> mObserved = new ArrayList<>();

	private final TableModelListener mNodeListener = e -> scheduleRefresh();
	private final AttributesListener mRegistryListener = e -> scheduleRefresh();
	private final TreeModelListener mTreeListener = new TreeModelListener() {
		public void treeNodesChanged(TreeModelEvent e) {
			scheduleRefresh();
		}

		public void treeNodesInserted(TreeModelEvent e) {
			scheduleRefresh();
		}

		public void treeNodesRemoved(TreeModelEvent e) {
			scheduleRefresh();
		}

		public void treeStructureChanged(TreeModelEvent e) {
			scheduleRefresh();
		}
	};

	TasksPanel(Controller controller) {
		super(new BorderLayout());
		mController = controller;
		mShowDone = new JCheckBox(controller.getResourceString("tasks_show_done"));
		mShowDone.setFocusable(false);
		mShowDone.addActionListener(e -> refresh());
		mStatus.setForeground(UIManager.getColor("Label.disabledForeground"));
		JPanel top = new JPanel(new BorderLayout());
		top.setBorder(BorderFactory.createEmptyBorder(8, 10, 6, 10));
		top.add(mShowDone, BorderLayout.WEST);
		top.add(mStatus, BorderLayout.EAST);
		add(top, BorderLayout.NORTH);

		mList = new JList<Object>(mModel) {
			public boolean getScrollableTracksViewportWidth() {
				return true;
			}
		};
		mList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		mList.setCellRenderer(new Renderer());
		mList.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent e) {
				int index = mList.locationToIndex(e.getPoint());
				if (index < 0 || !mList.getCellBounds(index, index).contains(
						e.getPoint())) {
					return;
				}
				Object item = mModel.get(index);
				if (!(item instanceof Task)) {
					return;
				}
				if (e.getX() < 30) {
					toggleDone((Task) item);
				} else {
					mList.setSelectedIndex(index);
					show((Task) item, e.getClickCount() >= 2);
				}
			}
		});
		mList.addKeyListener(new KeyAdapter() {
			public void keyPressed(KeyEvent e) {
				Object item = mList.getSelectedValue();
				if (!(item instanceof Task)) {
					return;
				}
				if (e.getKeyCode() == KeyEvent.VK_SPACE) {
					toggleDone((Task) item);
					e.consume();
				} else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
					show((Task) item, true);
					e.consume();
				}
			}
		});
		// headers cannot be selected: move on to the next task
		mList.addListSelectionListener(e -> {
			int i = mList.getSelectedIndex();
			if (!e.getValueIsAdjusting() && i >= 0
					&& !(mModel.get(i) instanceof Task)) {
				int next = i + 1 < mModel.size() ? i + 1 : i - 1;
				if (next >= 0 && mModel.get(next) instanceof Task) {
					mList.setSelectedIndex(next);
				} else {
					mList.clearSelection();
				}
			} else if (!e.getValueIsAdjusting() && i >= 0
					&& mList.hasFocus()) {
				show((Task) mModel.get(i), false);
			}
		});
		JScrollPane scroll = new JScrollPane(mList,
				JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
				JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		add(scroll, BorderLayout.CENTER);

		mRefresh = new Timer(200, e -> refresh());
		mRefresh.setRepeats(false);
	}

	public void mapChanged(MindMap map) {
		if (mMap != map) {
			detach();
			mMap = map;
			if (mMap instanceof TreeModel) {
				((TreeModel) mMap).addTreeModelListener(mTreeListener);
			}
			if (mMap != null) {
				registry().addAttributesListener(mRegistryListener);
			}
		}
		refresh();
	}

	public void focusTab() {
		mList.requestFocusInWindow();
		if (mList.getSelectedIndex() < 0) {
			for (int i = 0; i < mModel.size(); i++) {
				if (mModel.get(i) instanceof Task) {
					mList.setSelectedIndex(i);
					break;
				}
			}
		}
	}

	private void detach() {
		if (mMap instanceof TreeModel) {
			((TreeModel) mMap).removeTreeModelListener(mTreeListener);
		}
		if (mMap != null) {
			registry().removeAttributesListener(mRegistryListener);
		}
		unobserve();
	}

	private void unobserve() {
		for (NodeAttributeTableModel m : mObserved) {
			m.removeTableModelListener(mNodeListener);
		}
		mObserved.clear();
	}

	private AttributeRegistry registry() {
		return mMap.getRegistry().getAttributes();
	}

	private void scheduleRefresh() {
		if (isShowing()) {
			mRefresh.restart();
		}
	}

	// ------------------------------------------------------------------
	// finding tasks

	private void refresh() {
		Object selected = mList.getSelectedValue();
		MindMapNode selectedNode = selected instanceof Task ? ((Task) selected).node
				: null;
		unobserve();
		List<Task> tasks = new ArrayList<>();
		if (mMap != null) {
			collect(mMap.getRootNode(), tasks);
		}
		LocalDate today = LocalDate.now();
		List<List<Task>> groups = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			groups.add(new ArrayList<>());
		}
		int open = 0, overdue = 0;
		for (Task t : tasks) {
			int g;
			if (t.done) {
				g = 5;
			} else if (t.when() == null) {
				g = 4;
			} else if (t.when().isBefore(today)) {
				g = 0;
				overdue++;
			} else if (t.when().equals(today)) {
				g = 1;
			} else if (!t.when().isAfter(today.plusDays(7))) {
				g = 2;
			} else {
				g = 3;
			}
			if (!t.done) {
				open++;
			}
			if (g < 5 || mShowDone.isSelected()) {
				groups.get(g).add(t);
			}
		}
		String[] titles = { "tasks_overdue", "tasks_today", "tasks_week",
				"tasks_later", "tasks_no_date", "tasks_done" };
		mModel.clear();
		int select = -1;
		for (int g = 0; g < groups.size(); g++) {
			List<Task> group = groups.get(g);
			if (group.isEmpty()) {
				continue;
			}
			group.sort((a, b) -> {
				if (a.when() != null && b.when() != null
						&& !a.when().equals(b.when())) {
					return a.when().compareTo(b.when());
				}
				return Integer.compare(a.order, b.order);
			});
			mModel.addElement(mController.getResourceString(titles[g]) + "  "
					+ group.size());
			for (Task t : group) {
				if (t.node == selectedNode) {
					select = mModel.size();
				}
				mModel.addElement(t);
			}
		}
		if (mModel.isEmpty()) {
			mModel.addElement(mController.getResourceString(mMap == null ? "tasks_none"
					: "tasks_none_hint"));
		}
		if (select >= 0) {
			mList.setSelectedIndex(select);
		}
		mStatus.setText(MessageFormat.format(
				mController.getResourceString(overdue > 0 ? "tasks_count_overdue"
						: "tasks_count"), Integer.valueOf(open), Integer
						.valueOf(overdue)));
	}

	private void collect(MindMapNode node, List<Task> tasks) {
		NodeAttributeTableModel attributes = node.getAttributes();
		if (attributes != null) {
			attributes.addTableModelListener(mNodeListener);
			mObserved.add(attributes);
			Task task = taskOf(node, attributes);
			if (task != null) {
				task.order = tasks.size();
				tasks.add(task);
			}
		}
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			collect((MindMapNode) it.next(), tasks);
		}
	}

	private Task taskOf(MindMapNode node, NodeAttributeTableModel attributes) {
		LocalDate due = null;
		int dueRank = Integer.MAX_VALUE;
		String status = null;
		Boolean doneFlag = null;
		for (int i = 0; i < attributes.getRowCount(); i++) {
			String name = String.valueOf(attributes.getName(i));
			Object v = attributes.getValue(i);
			String value = v == null ? "" : v.toString().trim();
			String key = name.trim().toLowerCase(Locale.ROOT);
			AttributeRegistryElement element = registry().getElement(name);
			PropertyType type = element != null ? element.getType()
					: PropertyType.TEXT;
			if (type == PropertyType.DATE && !value.isEmpty()) {
				LocalDate d = PropertyType.date(value);
				int rank = dueRank(key);
				if (d != null && rank < dueRank) {
					due = d;
					dueRank = rank;
				}
			} else if (STATUS_NAMES.contains(key)) {
				status = value;
			} else if (DONE_NAMES.contains(key)) {
				doneFlag = PropertyType.bool(value);
				if (doneFlag == null) {
					doneFlag = Boolean.FALSE;
				}
			}
		}
		java.time.LocalDateTime reminder = reminderOf(node);
		if (due == null && reminder != null) {
			due = reminder.toLocalDate();
		}
		if (due == null && status == null && doneFlag == null) {
			return null;
		}
		Task t = new Task();
		t.node = node;
		t.text = oneLine(node);
		MindMapNode parent = node.getParentNode();
		t.parent = parent == null ? "" : oneLine(parent);
		t.due = due;
		t.reminder = reminder;
		t.status = status;
		t.done = doneFlag != null ? doneFlag.booleanValue() : status != null
				&& DONE_VALUES.contains(status.toLowerCase(Locale.ROOT));
		return t;
	}

	/** The node's reminder (Tools > Reminder), or null. */
	private static java.time.LocalDateTime reminderOf(MindMapNode node) {
		for (Object hook : node.getActivatedHooks()) {
			if (hook instanceof freebranch.modes.common.plugins.ReminderHookBase) {
				long at = ((freebranch.modes.common.plugins.ReminderHookBase) hook)
						.getRemindUserAt();
				if (at > 0) {
					return java.time.LocalDateTime.ofInstant(
							java.time.Instant.ofEpochMilli(at),
							java.time.ZoneId.systemDefault());
				}
			}
		}
		return null;
	}

	/** Lower is a better match for the due date. */
	private static int dueRank(String name) {
		for (int i = 0; i < DUE_HINTS.length; i++) {
			if (name.contains(DUE_HINTS[i])) {
				return i;
			}
		}
		return DUE_HINTS.length;
	}

	private static String oneLine(MindMapNode node) {
		String s = node.getPlainTextContent().replaceAll("\\s+", " ").trim();
		return s.length() > 60 ? s.substring(0, 59) + "…" : s;
	}

	// ------------------------------------------------------------------
	// actions

	private void show(Task task, boolean focusMap) {
		if (!NodeNavigator.reveal(mController, task.node)) {
			return;
		}
		NodeNavigator.keepUnfolded();
		if (focusMap) {
			mController.obtainFocusForSelected();
		} else {
			SwingUtilities.invokeLater(() -> mList.requestFocusInWindow());
		}
	}

	/**
	 * Marks the task done (or not): sets its done property if it has one,
	 * otherwise its status, otherwise adds a "Done" property.
	 */
	private void toggleDone(Task task) {
		if (mMap == null || mMap.isReadOnly()) {
			return;
		}
		boolean done = !task.done;
		NodeAttributeTableModel attributes = task.node.getAttributes();
		int doneRow = -1, statusRow = -1;
		for (int i = 0; i < attributes.getRowCount(); i++) {
			String key = String.valueOf(attributes.getName(i)).trim()
					.toLowerCase(Locale.ROOT);
			if (DONE_NAMES.contains(key)) {
				doneRow = i;
			} else if (STATUS_NAMES.contains(key)) {
				statusRow = i;
			}
		}
		if (doneRow >= 0) {
			attributes.setValueAt(Boolean.toString(done), doneRow, 1);
		} else if (statusRow >= 0) {
			String name = String.valueOf(attributes.getName(statusRow));
			attributes.setValueAt(statusValue(name, done), statusRow, 1);
		} else {
			attributes.getAttributeController().performInsertRow(attributes,
					attributes.getRowCount(),
					mController.getResourceString("tasks_done_property"),
					Boolean.toString(done));
		}
		refresh();
	}

	/** A status value used in the map that means done (or open). */
	private String statusValue(String name, boolean done) {
		AttributeRegistryElement element = registry().getElement(name);
		String fallback = done ? "done" : "open";
		if (element == null) {
			return fallback;
		}
		String firstOpen = null;
		for (int i = 0; i < element.getValues().getSize(); i++) {
			String v = String.valueOf(element.getValues().getElementAt(i));
			boolean isDone = DONE_VALUES.contains(v.toLowerCase(Locale.ROOT));
			if (done && isDone && !v.toLowerCase(Locale.ROOT).startsWith("cancel")) {
				return v;
			}
			if (!done && !isDone) {
				if (v.equalsIgnoreCase("open") || v.equalsIgnoreCase("to do")
						|| v.equalsIgnoreCase("todo")) {
					return v;
				}
				if (firstOpen == null) {
					firstOpen = v;
				}
			}
		}
		return !done && firstOpen != null ? firstOpen : fallback;
	}

	// ------------------------------------------------------------------
	// drawing

	private final class Renderer extends JPanel implements
			ListCellRenderer<Object> {
		private final JCheckBox mBox = new JCheckBox();
		private final JLabel mText = new JLabel();
		private final JLabel mDetail = new JLabel();
		private final JLabel mHeader = new JLabel();
		private final JPanel mTaskPanel = new JPanel(new BorderLayout(4, 0));
		private final DateTimeFormatter mDates = DateTimeFormatter
				.ofLocalizedDate(FormatStyle.MEDIUM);

		Renderer() {
			super(new BorderLayout());
			mBox.setOpaque(false);
			mBox.setVerticalAlignment(JCheckBox.TOP);
			mText.setMinimumSize(new Dimension(0, 0));
			mDetail.setMinimumSize(new Dimension(0, 0));
			mDetail.setFont(mDetail.getFont().deriveFont(
					mDetail.getFont().getSize2D() - 1f));
			JPanel lines = new JPanel(new BorderLayout(0, 1));
			lines.setOpaque(false);
			lines.add(mText, BorderLayout.NORTH);
			lines.add(mDetail, BorderLayout.SOUTH);
			mTaskPanel.setOpaque(false);
			mTaskPanel.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 10));
			mTaskPanel.add(mBox, BorderLayout.WEST);
			mTaskPanel.add(lines, BorderLayout.CENTER);
			mHeader.setFont(mHeader.getFont().deriveFont(Font.BOLD));
			mHeader.setBorder(BorderFactory.createEmptyBorder(10, 10, 3, 10));
		}

		public Component getListCellRendererComponent(JList<?> list,
				Object value, int index, boolean isSelected,
				boolean cellHasFocus) {
			removeAll();
			Color dim = UIManager.getColor("Label.disabledForeground");
			if (!(value instanceof Task)) {
				String text = String.valueOf(value);
				// long hints wrap
				mHeader.setText(text.length() > 40 ? "<html><body style='width:"
						+ Math.max(120, list.getWidth() - 40) + "px'>"
						+ escape(text) + "</body></html>" : text);
				mHeader.setForeground(dim != null ? dim : list.getForeground());
				add(mHeader, BorderLayout.CENTER);
				setBackground(list.getBackground());
				return this;
			}
			Task t = (Task) value;
			Color fg = isSelected ? list.getSelectionForeground() : list
					.getForeground();
			mBox.setSelected(t.done);
			mText.setText(t.done ? "<html><s>" + escape(t.text)
					+ "</s></html>" : t.text);
			mText.setForeground(isSelected ? fg : t.done && dim != null ? dim
					: fg);
			mDetail.setText(detail(t));
			LocalDate today = LocalDate.now();
			boolean late = !t.done && t.due != null && t.due.isBefore(today);
			Color error = UIManager.getColor("Component.error.focusedBorderColor");
			mDetail.setForeground(isSelected ? fg : late && error != null ? error
					: dim != null ? dim : fg);
			add(mTaskPanel, BorderLayout.CENTER);
			setBackground(isSelected ? list.getSelectionBackground() : list
					.getBackground());
			return this;
		}

		private String detail(Task t) {
			List<String> parts = new ArrayList<>();
			if (t.due != null) {
				long days = ChronoUnit.DAYS.between(LocalDate.now(), t.due);
				String when;
				if (days == 0) {
					when = mController.getResourceString("tasks_due_today");
				} else if (days < 0) {
					when = MessageFormat.format(
							mController.getResourceString("tasks_days_late"),
							Long.valueOf(-days));
				} else if (days == 1) {
					when = mController.getResourceString("tasks_due_tomorrow");
				} else {
					when = MessageFormat.format(
							mController.getResourceString("tasks_in_days"),
							Long.valueOf(days));
				}
				parts.add(t.due.format(mDates.withLocale(Locale.getDefault()))
						+ " (" + when + ")");
			}
			if (t.reminder != null) {
				parts.add("🔔 " + t.reminder.toLocalTime().format(
						DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
								.withLocale(Locale.getDefault())));
			}
			if (t.status != null && !t.status.isEmpty()) {
				parts.add(t.status);
			}
			if (!t.parent.isEmpty()) {
				parts.add(t.parent);
			}
			return parts.isEmpty() ? " " : String.join("  ·  ", parts);
		}
	}

	private static String escape(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">",
				"&gt;");
	}
}
