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
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.net.URL;
import java.time.LocalDate;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;

import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.ModeController;
import freebranch.modes.attributes.AttributeRegistry;
import freebranch.modes.attributes.AttributeRegistryElement;
import freebranch.modes.attributes.NodeAttributeTableModel;
import freebranch.modes.attributes.MapSettings;
import freebranch.modes.attributes.PropertyType;
import freebranch.view.mindmapview.NodeView;

/**
 * Side bar tab with the properties (attributes) of the selected node, each
 * with an editor that fits its type (number, date, yes/no, choice, link,
 * text). Changes go through the attribute controller, so they can be
 * undone. Clicking a property name sets its type for the whole map.
 */
public class PropertiesPanel extends JPanel implements SideBar.Tab {

	private final Controller mController;
	private final JPanel mRows = new JPanel(new GridBagLayout());
	private final JLabel mTitle = new JLabel(" ");
	private final JComboBox mNewName = new JComboBox();
	private final JButton mAdd;
	private MindMapNode mNode;
	private NodeAttributeTableModel mModel;
	private ModeController mListened;
	/** True while this panel changes the node (no rebuild in between). */
	private boolean mEditing;

	private final TableModelListener mModelListener = new TableModelListener() {
		public void tableChanged(TableModelEvent e) {
			if (!mEditing) {
				SwingUtilities.invokeLater(() -> rebuild());
			}
		}
	};

	private final ModeController.NodeSelectionListener mSelection = new ModeController.NodeSelectionListener() {
		public void onUpdateNodeHook(MindMapNode node) {
		}

		public void onFocusNode(NodeView node) {
			if (node != null) {
				show(node.getModel());
			}
		}

		public void onLostFocusNode(NodeView node) {
		}

		public void onSaveNode(MindMapNode node) {
		}

		public void onSelectionChange(NodeView pNode, boolean pIsSelected) {
		}
	};

	PropertiesPanel(Controller controller) {
		super(new BorderLayout());
		mController = controller;
		mTitle.setBorder(BorderFactory.createEmptyBorder(8, 10, 6, 10));
		mTitle.setFont(mTitle.getFont().deriveFont(Font.BOLD));
		add(mTitle, BorderLayout.NORTH);

		mRows.setBorder(BorderFactory.createEmptyBorder(2, 10, 6, 6));
		JPanel holder = new JPanel(new BorderLayout());
		holder.add(mRows, BorderLayout.NORTH);
		JScrollPane scroll = new JScrollPane(holder);
		scroll.setBorder(BorderFactory.createEmptyBorder());
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		add(scroll, BorderLayout.CENTER);

		mNewName.setEditable(true);
		mNewName.putClientProperty("JTextField.placeholderText",
				controller.getResourceString("properties_new_name"));
		mAdd = new JButton(controller.getResourceString("properties_add"));
		mAdd.addActionListener(e -> addProperty());
		JPanel bottom = new JPanel(new BorderLayout(6, 0));
		bottom.setBorder(BorderFactory.createEmptyBorder(6, 10, 10, 10));
		bottom.add(mNewName, BorderLayout.CENTER);
		bottom.add(mAdd, BorderLayout.EAST);
		add(bottom, BorderLayout.SOUTH);
	}

	public void mapChanged(MindMap map) {
		ModeController mc = mController.getModeController();
		if (mListened != mc) {
			if (mListened != null) {
				mListened.deregisterNodeSelectionListener(mSelection);
			}
			mListened = mc;
			if (mc != null) {
				mc.registerNodeSelectionListener(mSelection, false);
			}
		}
		show(mc != null ? mc.getSelected() : null);
	}

	public void focusTab() {
		mNewName.requestFocusInWindow();
	}

	private void show(MindMapNode node) {
		if (mModel != null) {
			mModel.removeTableModelListener(mModelListener);
		}
		mNode = node;
		mModel = node != null ? node.getAttributes() : null;
		if (mModel != null) {
			mModel.addTableModelListener(mModelListener);
		}
		rebuild();
	}

	private AttributeRegistry registry() {
		return mNode.getMap().getRegistry().getAttributes();
	}

	private void rebuild() {
		mRows.removeAll();
		boolean enabled = mNode != null && mModel != null;
		mNewName.setEnabled(enabled);
		mAdd.setEnabled(enabled);
		if (!enabled) {
			mTitle.setText(" ");
			revalidate();
			repaint();
			return;
		}
		String text = mNode.getPlainTextContent().replaceAll("\\s+", " ")
				.trim();
		mTitle.setText(text.length() > 40 ? text.substring(0, 39) + "…"
				: text);
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = 0;
		c.insets = new Insets(3, 0, 3, 6);
		c.anchor = GridBagConstraints.WEST;
		int shown = 0;
		for (int row = 0; row < mModel.getRowCount(); row++) {
			String name = (String) mModel.getName(row);
			if (MapSettings.isSetting(name)) {
				continue; // in the "Map settings" section below
			}
			shown++;
			String value = String.valueOf(mModel.getValue(row));
			AttributeRegistryElement element = registry().getElement(name);
			PropertyType type = element != null ? element.getType()
					: PropertyType.TEXT;

			c.gridx = 0;
			c.weightx = 0;
			c.fill = GridBagConstraints.NONE;
			mRows.add(nameButton(name, element, type), c);

			c.gridx = 1;
			c.weightx = 1;
			c.fill = GridBagConstraints.HORIZONTAL;
			mRows.add(editor(row, name, value, type, element), c);

			c.gridx = 2;
			c.weightx = 0;
			c.fill = GridBagConstraints.NONE;
			JButton remove = smallButton("✕",
					mController.getResourceString("properties_remove"));
			final int r = row;
			remove.addActionListener(e -> change(() -> mModel
					.getAttributeController().performRemoveRow(mModel, r)));
			mRows.add(remove, c);
			c.gridy++;
		}
		if (shown == 0) {
			JLabel empty = new JLabel(mController
					.getResourceString("properties_none"));
			empty.setForeground(UIManager.getColor("Label.disabledForeground"));
			c.gridx = 0;
			c.gridwidth = 3;
			mRows.add(empty, c);
			c.gridwidth = 1;
			c.gridy++;
		}
		mapSettings(c);
		// names known in this map as suggestions for new properties
		Object typed = mNewName.getEditor().getItem();
		mNewName.removeAllItems();
		for (int i = 0; i < registry().size(); i++) {
			if (!MapSettings.isSetting(registry().getKey(i))) {
				mNewName.addItem(registry().getKey(i));
			}
		}
		mNewName.setSelectedItem(null);
		mNewName.getEditor().setItem(typed == null ? "" : typed);
		revalidate();
		repaint();
	}

	/**
	 * The "Map settings" section: settings of the whole map (e.g. its report
	 * stylesheet), kept as "map:" properties of the root node.
	 */
	private void mapSettings(GridBagConstraints c) {
		final MindMap map = mNode.getMap();
		JLabel header = new JLabel(mController
				.getResourceString("map_settings"));
		header.setFont(header.getFont().deriveFont(Font.BOLD));
		header.setBorder(BorderFactory.createCompoundBorder(BorderFactory
				.createMatteBorder(1, 0, 0, 0, UIManager
						.getColor("Component.borderColor")), BorderFactory
				.createEmptyBorder(10, 0, 2, 0)));
		c.gridx = 0;
		c.gridwidth = 3;
		c.weightx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(14, 0, 3, 6);
		mRows.add(header, c);
		c.gridy++;
		c.insets = new Insets(3, 0, 3, 6);
		c.gridwidth = 1;
		java.util.Map<String, String> settings = MapSettings.all(map);
		for (final java.util.Map.Entry<String, String> s : settings.entrySet()) {
			c.gridx = 0;
			c.weightx = 0;
			c.fill = GridBagConstraints.NONE;
			JLabel name = new JLabel(s.getKey());
			name.setToolTipText(MapSettings.PREFIX + s.getKey());
			mRows.add(name, c);
			c.gridx = 1;
			c.weightx = 1;
			c.fill = GridBagConstraints.HORIZONTAL;
			final JTextField field = new ShortcutSafeTextField();
			field.setText(s.getValue());
			Runnable commit = () -> {
				if (!field.getText().equals(s.getValue())) {
					change(() -> MapSettings.set(map, s.getKey(), field
							.getText()));
				}
			};
			field.addActionListener(e -> commit.run());
			field.addFocusListener(new FocusAdapter() {
				public void focusLost(FocusEvent e) {
					if (!e.isTemporary()) {
						commit.run();
					}
				}
			});
			mRows.add(field, c);
			c.gridx = 2;
			c.weightx = 0;
			c.fill = GridBagConstraints.NONE;
			JButton remove = smallButton("✕",
					mController.getResourceString("properties_remove"));
			remove.addActionListener(e -> change(() -> MapSettings.set(map, s
					.getKey(), null)));
			mRows.add(remove, c);
			c.gridy++;
		}
		JButton add = new JButton(mController
				.getResourceString("map_settings_add"));
		add.putClientProperty("JButton.buttonType", "borderless");
		add.setFocusable(false);
		add.setToolTipText(mController.getResourceString("map_settings_tip"));
		add.addActionListener(e -> {
			String key = JOptionPane.showInputDialog(this, mController
					.getResourceString("map_settings_name"));
			if (key == null || key.trim().isEmpty()) {
				return;
			}
			String value = JOptionPane.showInputDialog(this, mController
					.getResourceString("map_settings_value"));
			if (value != null && !value.trim().isEmpty()) {
				change(() -> MapSettings.set(map, key.trim(), value.trim()));
			}
		});
		c.gridx = 0;
		c.gridwidth = 3;
		mRows.add(add, c);
		c.gridwidth = 1;
		c.gridy++;
	}

	/** Property name; click to choose its type. */
	private JComponent nameButton(final String name,
			final AttributeRegistryElement element, PropertyType type) {
		JButton b = new JButton(name);
		b.putClientProperty("JButton.buttonType", "borderless");
		b.setToolTipText(mController.getResourceString("properties_type_"
				+ type.getId()));
		b.setHorizontalAlignment(JButton.LEFT);
		b.setFocusable(false);
		b.addActionListener(e -> typeMenu(mController, element,
				t -> setType(element, t)).show(b, 0, b.getHeight()));
		return b;
	}

	/** Receives the type picked in {@link #typeMenu} (null: automatic). */
	interface TypeChoice {
		void picked(PropertyType type);
	}

	/** Menu to choose the type of a property: automatic or a fixed type. */
	static JPopupMenu typeMenu(Controller controller,
			AttributeRegistryElement element, final TypeChoice choice) {
		JPopupMenu menu = new JPopupMenu();
		ButtonGroup group = new ButtonGroup();
		JRadioButtonMenuItem auto = new JRadioButtonMenuItem(
				controller.getResourceString("properties_type_auto"),
				element == null || element.getExplicitType() == null);
		auto.addActionListener(ev -> choice.picked(null));
		group.add(auto);
		menu.add(auto);
		menu.addSeparator();
		for (final PropertyType t : PropertyType.values()) {
			JRadioButtonMenuItem item = new JRadioButtonMenuItem(
					controller.getResourceString("properties_type_"
							+ t.getId()), element != null
							&& element.getExplicitType() == t);
			item.addActionListener(ev -> choice.picked(t));
			group.add(item);
			menu.add(item);
		}
		if (element != null && element.getType() == PropertyType.NUMBER) {
			menu.addSeparator();
			final javax.swing.JCheckBoxMenuItem sum = new javax.swing.JCheckBoxMenuItem(
					controller.getResourceString("properties_sum"),
					element.isSumOnParents());
			sum.addActionListener(ev -> {
				element.setSumOnParents(sum.isSelected());
				if (controller.getMap() != null) {
					controller.getMap().setSaved(false);
					controller.getMap().getRegistry().getAttributes()
							.fireStateChanged();
				}
			});
			menu.add(sum);
		}
		if (element != null && controller.getMap() != null
				&& !controller.getMap().isReadOnly()) {
			menu.addSeparator();
			javax.swing.JMenuItem rename = new javax.swing.JMenuItem(
					controller.getResourceString("properties_rename"));
			rename.addActionListener(ev -> renameProperty(controller, element));
			menu.add(rename);
			javax.swing.JMenuItem delete = new javax.swing.JMenuItem(
					controller.getResourceString("properties_delete_all"));
			delete.addActionListener(ev -> deleteProperty(controller, element));
			menu.add(delete);
		}
		return menu;
	}

	/** Renames a property on all nodes (keeps its type and sum setting). */
	private static void renameProperty(Controller controller,
			AttributeRegistryElement element) {
		String oldName = element.getKey().toString();
		Object input = javax.swing.JOptionPane.showInputDialog(controller
				.getFrame().getJFrame(), java.text.MessageFormat.format(
				controller.getResourceString("properties_rename_prompt"),
				oldName), controller.getResourceString("properties_rename"),
				javax.swing.JOptionPane.PLAIN_MESSAGE, null, null, oldName);
		String newName = input == null ? "" : input.toString().trim();
		if (newName.isEmpty() || newName.equals(oldName)) {
			return;
		}
		PropertyType type = element.getExplicitType();
		boolean sum = element.isSumOnParents();
		AttributeRegistry registry = controller.getMap().getRegistry()
				.getAttributes();
		registry.getAttributeController().performReplaceAtributeName(oldName,
				newName);
		AttributeRegistryElement renamed = registry.getElement(newName);
		if (renamed != null) {
			if (type != null && renamed.getExplicitType() == null) {
				renamed.setExplicitType(type);
			}
			if (!sum) {
				renamed.setSumOnParents(false);
			}
		}
		controller.getMap().setSaved(false);
		registry.fireStateChanged();
	}

	/** Removes a property from all nodes of the map, after asking. */
	private static void deleteProperty(Controller controller,
			AttributeRegistryElement element) {
		String name = element.getKey().toString();
		int answer = javax.swing.JOptionPane.showConfirmDialog(controller
				.getFrame().getJFrame(), java.text.MessageFormat.format(
				controller.getResourceString("properties_delete_confirm"),
				name), controller.getResourceString("properties_delete_all"),
				javax.swing.JOptionPane.OK_CANCEL_OPTION,
				javax.swing.JOptionPane.WARNING_MESSAGE);
		if (answer != javax.swing.JOptionPane.OK_OPTION) {
			return;
		}
		AttributeRegistry registry = controller.getMap().getRegistry()
				.getAttributes();
		registry.getAttributeController().performRemoveAttribute(name);
		controller.getMap().setSaved(false);
		registry.fireStateChanged();
	}

	/** Sets the type of a property for the whole map. */
	static void applyType(MindMap map, AttributeRegistryElement element,
			PropertyType type) {
		if (element != null) {
			element.setExplicitType(type);
			map.setSaved(false);
			// labels on the map show the new type
			map.getRegistry().getAttributes().fireStateChanged();
		}
	}

	private void setType(AttributeRegistryElement element, PropertyType type) {
		applyType(mNode.getMap(), element, type);
		rebuild();
	}

	private JComponent editor(final int row, String name, String value,
			final PropertyType type, AttributeRegistryElement element) {
		switch (type) {
		case CHECKBOX: {
			final JCheckBox box = new JCheckBox();
			Boolean b = PropertyType.bool(value);
			box.setSelected(b != null && b.booleanValue());
			box.addActionListener(e -> setValue(row,
					Boolean.toString(box.isSelected())));
			return box;
		}
		case CHOICE: {
			final JComboBox combo = new JComboBox();
			combo.setEditable(true);
			if (element != null) {
				for (int i = 0; i < element.getValues().getSize(); i++) {
					combo.addItem(element.getValues().getElementAt(i));
				}
			}
			combo.setSelectedItem(value);
			combo.addActionListener(e -> {
				Object v = combo.getSelectedItem();
				if (v != null && !v.toString().equals(value)) {
					setValue(row, v.toString());
				}
			});
			return combo;
		}
		case DATE:
			return withButton(textEditor(row, value, type), "📅",
					mController.getResourceString("properties_pick_date"),
					(field, button) -> pickDate(row, field, button));
		case LINK:
			return withButton(textEditor(row, value, type), "↗",
					mController.getResourceString("properties_open_link"),
					(field, button) -> openLink(field.getText()));
		default:
			return textEditor(row, value, type);
		}
	}

	private interface ButtonAction {
		void run(JTextField field, JButton button);
	}

	private JComponent withButton(final JTextField field, String label,
			String tip, final ButtonAction action) {
		final JButton button = smallButton(label, tip);
		button.addActionListener(e -> action.run(field, button));
		JPanel p = new JPanel(new BorderLayout(2, 0));
		p.add(field, BorderLayout.CENTER);
		p.add(button, BorderLayout.EAST);
		return p;
	}

	/** Text field that stores its value on Enter or when leaving it. */
	private JTextField textEditor(final int row, final String value,
			final PropertyType type) {
		final JTextField field = new ShortcutSafeTextField();
		field.setText(value);
		if (type == PropertyType.NUMBER) {
			field.setHorizontalAlignment(JTextField.RIGHT);
		}
		if (type == PropertyType.DATE) {
			field.putClientProperty("JTextField.placeholderText", "yyyy-mm-dd");
		}
		final Runnable commit = () -> {
			String input = field.getText();
			if (!type.accepts(input)) {
				field.putClientProperty("JComponent.outline", "error");
				return;
			}
			field.putClientProperty("JComponent.outline", null);
			String normalized = type.normalize(input);
			if (!normalized.equals(value)) {
				setValue(row, normalized);
			}
		};
		field.addActionListener(e -> commit.run());
		field.addFocusListener(new FocusAdapter() {
			public void focusLost(FocusEvent e) {
				if (!e.isTemporary()) {
					commit.run();
				}
			}
		});
		return field;
	}

	private void pickDate(final int row, JTextField field, JButton button) {
		final JPopupMenu popup = new JPopupMenu();
		DatePicker picker = new DatePicker(PropertyType.date(field.getText()));
		picker.setBorder(BorderFactory.createEmptyBorder(6, 8, 8, 8));
		picker.setListener(date -> {
			popup.setVisible(false);
			setValue(row, date.toString());
		});
		popup.add(picker);
		popup.show(button, button.getWidth() - popup.getPreferredSize().width,
				button.getHeight());
		picker.focusGrid();
	}

	private void openLink(String text) {
		try {
			URL url = new URL(text.trim());
			if (freebranch.main.LinkSafety.confirm(mController.getFrame(), url,
					mNode != null && freebranch.modes.mindmapmode.EncryptedNodes.isShared(mNode
							.getMap()), false)) {
				mController.getFrame().openDocument(url);
			}
		} catch (Exception e) {
			mController.errorMessage(e.getLocalizedMessage());
		}
	}

	private JButton smallButton(String label, String tip) {
		JButton b = new JButton(label);
		b.putClientProperty("JButton.buttonType", "toolBarButton");
		b.setToolTipText(tip);
		b.setFocusable(false);
		b.setMargin(new Insets(1, 4, 1, 4));
		return b;
	}

	private void setValue(final int row, final String value) {
		change(() -> mModel.setValueAt(value, row, 1));
	}

	private void addProperty() {
		Object item = mNewName.getEditor().getItem();
		final String name = item == null ? "" : item.toString().trim();
		if (name.isEmpty() || mModel == null) {
			return;
		}
		mNewName.getEditor().setItem("");
		change(() -> mModel.insertRow(mModel.getRowCount(), name, ""));
		// put the cursor into the new property's editor
		SwingUtilities.invokeLater(() -> {
			Component[] parts = mRows.getComponents();
			for (int i = parts.length - 1; i >= 0; i--) {
				JComponent editor = findEditable(parts[i]);
				if (editor != null) {
					editor.requestFocusInWindow();
					break;
				}
			}
		});
	}

	private static JComponent findEditable(Component c) {
		if (c instanceof JTextField || c instanceof JCheckBox
				|| c instanceof JComboBox) {
			return (JComponent) c;
		}
		if (c instanceof JPanel) {
			Component[] children = ((JPanel) c).getComponents();
			for (int i = 0; i < children.length; i++) {
				JComponent found = findEditable(children[i]);
				if (found != null) {
					return found;
				}
			}
		}
		return null;
	}

	/** Runs a change of the node, then shows the result once. */
	private void change(Runnable r) {
		mEditing = true;
		try {
			r.run();
		} finally {
			mEditing = false;
		}
		rebuild();
	}
}
