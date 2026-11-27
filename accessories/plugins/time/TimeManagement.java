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
/*
 * Created on 04.02.2005
 */

package accessories.plugins.time;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.text.DateFormat;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.Vector;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import freebranch.controller.DatePicker;
import freebranch.main.Tools;
import freebranch.modes.MindMapNode;
import freebranch.modes.common.plugins.ReminderHookBase;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.modes.mindmapmode.hooks.MindMapHookAdapter;
import freebranch.view.mindmapview.NodeView;

/**
 * Reminder popup (Tools > Reminder, Ctrl+T): a small window next to the
 * selected node with quick choices (in one hour, tomorrow, next Monday), a
 * month picker and a time field. It sets or removes the reminder of the
 * selected nodes, or inserts the chosen date into the node text or as a
 * new child or sibling node. Reminders are stored as before (the reminder
 * node hook), so existing maps keep theirs.
 */
public class TimeManagement extends MindMapHookAdapter {

	public final static String REMINDER_HOOK_NAME = "plugins/TimeManagementReminder.xml";

	/** Date and time of the last reminder set, offered next time. */
	private static LocalDateTime sLast;

	private static JDialog sOpen;

	private MindMapController mController;
	private JDialog mDialog;
	private DatePicker mPicker;
	private JTextField mTime;

	public void startupMapHook() {
		super.startupMapHook();
		mController = super.getMindMapController();
		if (sOpen != null) {
			sOpen.dispose();
			sOpen = null;
		}
		List selected = mController.getSelecteds();
		if (selected.isEmpty()) {
			return;
		}
		MindMapNode node = (MindMapNode) selected.get(0);
		ReminderHookBase existing = TimeManagementOrganizer.getHook(node);
		LocalDateTime start;
		if (existing != null) {
			start = LocalDateTime.ofInstant(new Date(existing.getRemindUserAt())
					.toInstant(), ZoneId.systemDefault());
		} else if (sLast != null && sLast.isAfter(LocalDateTime.now())) {
			start = sLast;
		} else {
			// the next full hour
			start = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0)
					.plusHours(1);
		}
		buildDialog(node, existing, start);
	}

	private String text(String key) {
		return mController.getText(key);
	}

	private void buildDialog(MindMapNode node, ReminderHookBase existing,
			LocalDateTime start) {
		mDialog = new JDialog(mController.getFrame().getJFrame(), false);
		mDialog.setUndecorated(true);
		mDialog.setTitle(text("reminder_title"));
		sOpen = mDialog;
		JPanel content = new JPanel();
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		Color line = UIManager.getColor("Component.borderColor");
		content.setBorder(BorderFactory.createCompoundBorder(BorderFactory
				.createLineBorder(line != null ? line : Color.GRAY),
				BorderFactory.createEmptyBorder(10, 12, 12, 12)));

		JLabel title = new JLabel(text("reminder_title"));
		title.setFont(title.getFont().deriveFont(Font.BOLD));
		int count = mController.getSelecteds().size();
		JLabel nodeText = new JLabel(shorten(node.getPlainTextContent(), 40)
				+ (count > 1 ? "  (+" + (count - 1) + ")" : ""));
		nodeText.setForeground(UIManager.getColor("Label.disabledForeground"));
		content.add(left(title));
		content.add(left(nodeText));
		content.add(gap(8));

		if (existing != null) {
			JPanel current = new JPanel(new BorderLayout(8, 0));
			current.setOpaque(false);
			current.add(new JLabel("🔔 " + format(start)), BorderLayout.CENTER);
			JButton remove = link(text("reminder_remove"));
			remove.addActionListener(e -> {
				removeReminders();
				close();
			});
			current.add(remove, BorderLayout.EAST);
			content.add(left(current));
			content.add(gap(8));
		}

		// quick choices set the reminder right away
		LocalDate today = LocalDate.now();
		LocalTime nine = LocalTime.of(9, 0);
		JPanel quick = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		quick.setOpaque(false);
		quick.add(quickButton(text("reminder_in_hour"), LocalDateTime.now()
				.withSecond(0).withNano(0).plusHours(1)));
		quick.add(gapH(6));
		quick.add(quickButton(text("reminder_tomorrow"), today.plusDays(1)
				.atTime(nine)));
		quick.add(gapH(6));
		quick.add(quickButton(text("reminder_next_week"), today.with(
				TemporalAdjusters.next(DayOfWeek.MONDAY)).atTime(nine)));
		content.add(left(quick));
		content.add(gap(10));

		mPicker = new DatePicker(start.toLocalDate());
		content.add(left(mPicker));
		content.add(gap(8));

		JPanel timeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		timeRow.setOpaque(false);
		timeRow.add(new JLabel(text("reminder_time") + "  "));
		mTime = new JTextField(start.toLocalTime().format(
				DateTimeFormatter.ofPattern("HH:mm")), 5);
		mTime.setHorizontalAlignment(JTextField.CENTER);
		mTime.putClientProperty("JTextField.placeholderText", "hh:mm");
		timeRow.add(mTime);
		content.add(left(timeRow));
		content.add(gap(12));

		JPanel buttons = new JPanel(new BorderLayout(8, 0));
		buttons.setOpaque(false);
		final JButton insert = new JButton(text("reminder_insert_date") + "  ▾");
		insert.addActionListener(e -> insertMenu().show(insert, 0,
				insert.getHeight()));
		JButton set = new JButton(text("reminder_set"));
		set.addActionListener(e -> {
			if (setReminder()) {
				close();
			}
		});
		buttons.add(insert, BorderLayout.WEST);
		buttons.add(set, BorderLayout.EAST);
		content.add(left(buttons));
		mDialog.getRootPane().setDefaultButton(set);

		mDialog.setContentPane(content);
		Tools.addEscapeActionToDialog(mDialog, new AbstractAction() {
			public void actionPerformed(ActionEvent e) {
				close();
			}
		});
		// close when the user goes elsewhere (not for our own menus)
		mDialog.addWindowListener(new WindowAdapter() {
			public void windowDeactivated(WindowEvent e) {
				if (e.getOppositeWindow() == null
						|| e.getOppositeWindow().getOwner() != mDialog) {
					close();
				}
			}
		});
		mDialog.pack();
		place();
		mDialog.setVisible(true);
		SwingUtilities.invokeLater(() -> mPicker.focusGrid());
	}

	/** Below the selected node, kept on the screen. */
	private void place() {
		Rectangle screen = mController.getFrame().getJFrame()
				.getGraphicsConfiguration().getBounds();
		Point p;
		NodeView view = mController.getSelectedView();
		if (view != null && view.getMainView().isShowing()) {
			p = view.getMainView().getLocationOnScreen();
			p.y += view.getMainView().getHeight() + 6;
		} else {
			Rectangle f = mController.getFrame().getJFrame().getBounds();
			p = new Point(f.x + (f.width - mDialog.getWidth()) / 2, f.y
					+ (f.height - mDialog.getHeight()) / 2);
		}
		Dimension d = mDialog.getSize();
		p.x = Math.max(screen.x, Math.min(p.x, screen.x + screen.width
				- d.width));
		if (p.y + d.height > screen.y + screen.height) {
			p.y = Math.max(screen.y, screen.y + screen.height - d.height);
		}
		mDialog.setLocation(p);
	}

	private JPopupMenu insertMenu() {
		JPopupMenu menu = new JPopupMenu();
		menu.add(insertItem("reminder_insert_text", 0));
		menu.add(insertItem("reminder_insert_child", 1));
		menu.add(insertItem("reminder_insert_sibling", 2));
		return menu;
	}

	private JMenuItem insertItem(String key, final int where) {
		JMenuItem item = new JMenuItem(text(key));
		item.addActionListener(e -> {
			insertDate(where);
			close();
		});
		return item;
	}

	private JButton quickButton(String label, final LocalDateTime when) {
		JButton b = new JButton(label);
		b.putClientProperty("JButton.buttonType", "roundRect");
		b.setFocusable(false);
		b.setToolTipText(format(when));
		b.addActionListener(e -> {
			mPicker.setDate(when.toLocalDate());
			mTime.setText(when.toLocalTime().format(
					DateTimeFormatter.ofPattern("HH:mm")));
			if (setReminder()) {
				close();
			}
		});
		return b;
	}

	private static JButton link(String label) {
		JButton b = new JButton(label);
		b.putClientProperty("JButton.buttonType", "borderless");
		b.setFocusable(false);
		return b;
	}

	private static JComponent left(JComponent c) {
		c.setAlignmentX(0f);
		return c;
	}

	private static JComponent gap(int h) {
		JPanel p = new JPanel();
		p.setOpaque(false);
		p.setPreferredSize(new Dimension(1, h));
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
		p.setAlignmentX(0f);
		return p;
	}

	private static JComponent gapH(int w) {
		JPanel p = new JPanel();
		p.setOpaque(false);
		p.setPreferredSize(new Dimension(w, 1));
		return p;
	}

	private static String shorten(String s, int max) {
		String t = s == null ? "" : s.replaceAll("\\s+", " ").trim();
		return t.length() > max ? t.substring(0, max - 1) + "…" : t;
	}

	private static String format(LocalDateTime when) {
		return when.format(DateTimeFormatter.ofLocalizedDateTime(
				FormatStyle.MEDIUM, FormatStyle.SHORT));
	}

	/** The chosen date and time, or null if the time is not valid. */
	private LocalDateTime chosen() {
		String t = mTime.getText().trim();
		try {
			String[] parts = t.split("[:.h ]");
			int hour = Integer.parseInt(parts[0]);
			int minute = parts.length > 1 && !parts[1].isEmpty() ? Integer
					.parseInt(parts[1]) : 0;
			mTime.putClientProperty("JComponent.outline", null);
			return mPicker.getDate().atTime(LocalTime.of(hour, minute));
		} catch (Exception e) {
			mTime.putClientProperty("JComponent.outline", "error");
			mTime.requestFocusInWindow();
			return null;
		}
	}

	private boolean setReminder() {
		LocalDateTime when = chosen();
		if (when == null) {
			return false;
		}
		sLast = when;
		long millis = when.atZone(ZoneId.systemDefault()).toInstant()
				.toEpochMilli();
		for (Iterator i = mController.getSelecteds().iterator(); i.hasNext();) {
			MindMapNode node = (MindMapNode) i.next();
			if (TimeManagementOrganizer.getHook(node) != null) {
				addHook(node, 0L); // removes the present reminder
			}
			addHook(node, millis);
			ReminderHookBase hook = TimeManagementOrganizer.getHook(node);
			if (hook != null) {
				node.invokeHook(hook);
			}
			mController.nodeChanged(node);
		}
		return true;
	}

	private void removeReminders() {
		for (Iterator i = mController.getSelecteds().iterator(); i.hasNext();) {
			MindMapNode node = (MindMapNode) i.next();
			if (TimeManagementOrganizer.getHook(node) != null) {
				addHook(node, 0L);
			}
		}
	}

	/** 0: append to the node text, 1: new child, 2: new sibling. */
	private void insertDate(int where) {
		LocalDateTime when = chosen();
		if (when == null) {
			return;
		}
		String date = DateFormat.getDateInstance(DateFormat.SHORT).format(
				Date.from(when.atZone(ZoneId.systemDefault()).toInstant()));
		MindMapNode last = null;
		Vector changed = new Vector();
		for (Iterator i = mController.getSelecteds().iterator(); i.hasNext();) {
			MindMapNode node = (MindMapNode) i.next();
			MindMapNode target = node;
			if (where == 1) {
				target = mController.addNewNode(node, node.getChildCount(),
						node.isLeft());
			} else if (where == 2) {
				MindMapNode parent = node.isRoot() ? node : node
						.getParentNode();
				target = mController.addNewNode(parent, parent.getIndex(node)
						+ 1, node.isLeft());
			}
			String old = target.getText();
			mController.setNodeText(target, where == 0 && old != null
					&& !old.isEmpty() ? old + " " + date : date);
			last = target;
			changed.add(target);
		}
		if (last != null) {
			mController.select(last, changed);
		}
	}

	/** Adds the reminder hook, or removes it when pRemindAt is 0. */
	private void addHook(MindMapNode node, long pRemindAt) {
		Properties properties = new Properties();
		if (pRemindAt != 0L) {
			properties.put(ReminderHookBase.REMINDUSERAT,
					Long.toString(pRemindAt));
		}
		mController.addHook(node, Tools.getVectorWithSingleElement(node),
				REMINDER_HOOK_NAME, properties);
	}

	private void close() {
		if (mDialog != null && mDialog.isDisplayable()) {
			mDialog.dispose();
			if (sOpen == mDialog) {
				sOpen = null;
			}
			mController.getController().obtainFocusForSelected();
		}
	}

	public MindMapController getMindMapController() {
		return mController;
	}
}
