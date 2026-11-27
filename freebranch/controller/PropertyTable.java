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
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelListener;
import javax.swing.event.TreeModelEvent;
import javax.swing.event.TreeModelListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import javax.swing.tree.TreeModel;

import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.ModeController;
import freebranch.modes.attributes.AttributeRegistry;
import freebranch.modes.attributes.AttributeRegistryElement;
import freebranch.modes.attributes.NodeAttributeTableModel;
import freebranch.modes.attributes.MapSettings;
import freebranch.modes.attributes.PropertyTotals;
import freebranch.modes.attributes.PropertyType;
import freebranch.modes.mindmapmode.attributeactors.AttributesListener;
import freebranch.view.MapModule;
import freebranch.view.mindmapview.NodeView;

/**
 * Window with the properties of all nodes of the current map as a table: one
 * row per node, one column per property. Columns sort by their type (numbers
 * and dates by value), a filter narrows the rows, and cells are edited with
 * an editor for the property type. Changes go through the attribute
 * controller and can be undone. Selecting a row shows the node on the map;
 * selecting a node selects its row.
 */
public class PropertyTable extends JDialog {

	/** Shows the window, or hides it if it is already showing. */
	public static class ToggleAction extends AbstractAction {
		private final Controller mController;

		public ToggleAction(Controller controller) {
			super(controller.getResourceString("property_table"));
			mController = controller;
		}

		public void actionPerformed(ActionEvent e) {
			mController.getPropertyTable().toggle();
		}
	}

	private final Controller mController;
	private final Model mModel = new Model();
	private final JTable mTable;
	private final TableRowSorter<Model> mSorter;
	private final JTextField mFilter = new ShortcutSafeTextField();
	private final JCheckBox mAllNodes;
	/**
	 * Only the selected node and the nodes below it, with only the properties
	 * they use; the table follows the map selection.
	 */
	private final JCheckBox mBranch;
	/** Names added with "Add property" that no node uses yet. */
	private final Set<String> mAdded = new LinkedHashSet<>();
	private final JLabel mCount = new JLabel();
	private final Timer mRefresh;
	/** Column widths by property name, kept when the columns change. */
	private final Map<String, Integer> mWidths = new HashMap<>();

	private MindMap mMap;
	private ModeController mListened;
	private final List<NodeAttributeTableModel> mObserved = new ArrayList<>();
	/** True while the table changes the map selection or the other way. */
	private boolean mSyncing;

	private final TableModelListener mNodeListener = e -> scheduleRefresh();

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

	private final AttributesListener mRegistryListener = e -> scheduleRefresh();

	/**
	 * The node selected in the map. It always has a row, so that properties
	 * can be added to a node that has none yet.
	 */
	private MindMapNode mFocus;

	private final ModeController.NodeSelectionListener mSelection = new ModeController.NodeSelectionListener() {
		public void onUpdateNodeHook(MindMapNode node) {
		}

		public void onFocusNode(NodeView node) {
			if (node != null && !mSyncing) {
				mFocus = node.getModel();
				if (mBranch.isSelected() || !mModel.mNodes.contains(mFocus)) {
					// a node without properties: give it a row to fill in
					if (mTable.isEditing()) {
						mTable.getCellEditor().stopCellEditing();
					}
					refresh();
				}
				selectRow(mFocus);
			}
		}

		public void onLostFocusNode(NodeView node) {
		}

		public void onSaveNode(MindMapNode node) {
		}

		public void onSelectionChange(NodeView pNode, boolean pIsSelected) {
		}
	};

	PropertyTable(Controller controller) {
		super(controller.getFrame().getJFrame(), false);
		mController = controller;
		setDefaultCloseOperation(HIDE_ON_CLOSE);

		mTable = new JTable(mModel) {
			public TableCellRenderer getCellRenderer(int row, int column) {
				int col = convertColumnIndexToModel(column);
				if (col > 0
						&& mModel.typeOf(col) == PropertyType.CHECKBOX) {
					return mCheckRenderer;
				}
				return mRenderer;
			}

			public TableCellEditor getCellEditor(int row, int column) {
				return editorFor(convertColumnIndexToModel(column));
			}

			/**
			 * Typing into a cell replaces its value (like a spreadsheet);
			 * F2 or a double click edit the value that is there.
			 */
			public boolean editCellAt(int row, int column,
					java.util.EventObject e) {
				boolean editing = super.editCellAt(row, column, e);
				if (editing && e instanceof KeyEvent
						&& getEditorComponent() instanceof JTextField
						&& ((KeyEvent) e).getKeyCode() != KeyEvent.VK_F2) {
					((JTextField) getEditorComponent()).selectAll();
				}
				return editing;
			}

			/** Fill the window unless the columns need more room. */
			public boolean getScrollableTracksViewportWidth() {
				return getParent() != null
						&& getPreferredSize().width < getParent().getWidth();
			}

			public String getToolTipText(MouseEvent e) {
				int row = rowAtPoint(e.getPoint());
				if (row < 0) {
					return null;
				}
				return path(mModel.node(convertRowIndexToModel(row)));
			}
		};
		mTable.setFillsViewportHeight(true);
		mTable.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
		mTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		mTable.setRowHeight(Math.max(mTable.getRowHeight(), 24));
		mTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
		mTable.setShowVerticalLines(true);
		mTable.setShowHorizontalLines(true);
		mTable.getTableHeader().setReorderingAllowed(false);

		mSorter = new TableRowSorter<>(mModel);
		mTable.setRowSorter(mSorter);
		configureSorter();

		mTable.getSelectionModel().addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting() && !mSyncing) {
				showSelectedNode();
			}
		});
		// right click on a column header: choose the property type
		mTable.getTableHeader().addMouseListener(new MouseAdapter() {
			public void mousePressed(MouseEvent e) {
				maybeTypeMenu(e);
			}

			public void mouseReleased(MouseEvent e) {
				maybeTypeMenu(e);
			}
		});
		bindKeys();

		mFilter.putClientProperty("JTextField.placeholderText",
				controller.getResourceString("property_table_filter"));
		mFilter.putClientProperty("JTextField.showClearButton", Boolean.TRUE);
		mFilter.setColumns(18);
		mFilter.getDocument().addDocumentListener(new DocumentListener() {
			public void insertUpdate(DocumentEvent e) {
				applyFilter();
			}

			public void removeUpdate(DocumentEvent e) {
				applyFilter();
			}

			public void changedUpdate(DocumentEvent e) {
				applyFilter();
			}
		});
		mAllNodes = new JCheckBox(
				controller.getResourceString("property_table_all_nodes"));
		mAllNodes.setFocusable(false);
		mAllNodes.addActionListener(e -> refresh());
		mBranch = new JCheckBox(
				controller.getResourceString("property_table_branch"));
		mBranch.setFocusable(false);
		mBranch.addActionListener(e -> {
			refresh();
			if (mFocus != null) {
				selectRow(mFocus);
			}
		});
		JButton addColumn = new JButton(
				controller.getResourceString("property_table_add_column"));
		addColumn.setFocusable(false);
		addColumn.addActionListener(e -> addColumn());

		JPanel top = new JPanel(new BorderLayout(8, 0));
		top.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		left.add(mFilter);
		top.add(left, BorderLayout.WEST);
		JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		right.add(mBranch);
		right.add(mAllNodes);
		right.add(addColumn);
		top.add(right, BorderLayout.EAST);

		mCount.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));
		mCount.setForeground(UIManager.getColor("Label.disabledForeground"));

		JScrollPane scroll = new JScrollPane(mTable);
		scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0,
				UIManager.getColor("Component.borderColor")));
		getContentPane().add(top, BorderLayout.NORTH);
		getContentPane().add(scroll, BorderLayout.CENTER);
		getContentPane().add(mCount, BorderLayout.SOUTH);

		mRefresh = new Timer(150, e -> {
			if (mTable.isEditing()) {
				// wait until the edit is finished
				scheduleRefresh();
			} else {
				refresh();
			}
		});
		mRefresh.setRepeats(false);

		controller.getMapModuleManager().addListener(
				new MapModuleManager.MapModuleChangeObserver() {
					public boolean isMapModuleChangeAllowed(
							MapModule oldMapModule,
							freebranch.modes.Mode oldMode,
							MapModule newMapModule,
							freebranch.modes.Mode newMode) {
						return true;
					}

					public void beforeMapModuleChange(MapModule oldMapModule,
							freebranch.modes.Mode oldMode,
							MapModule newMapModule,
							freebranch.modes.Mode newMode) {
					}

					public void afterMapClose(MapModule oldMapModule,
							freebranch.modes.Mode oldMode) {
						if (isVisible()) {
							attach();
						}
					}

					public void afterMapModuleChange(MapModule oldMapModule,
							freebranch.modes.Mode oldMode,
							MapModule newMapModule,
							freebranch.modes.Mode newMode) {
						if (isVisible()) {
							attach();
						}
					}

					public void numberOfOpenMapInformation(int number,
							int pIndex) {
					}
				});

		setSize(900, 340);
	}

	// ------------------------------------------------------------------
	// showing and following the current map

	void toggle() {
		if (isVisible() && isActive()) {
			setVisible(false);
			mController.obtainFocusForSelected();
			return;
		}
		if (!isVisible()) {
			placeBelowMap();
			attach();
			setVisible(true);
		}
		toFront();
		mTable.requestFocusInWindow();
	}

	public void setVisible(boolean visible) {
		if (!visible) {
			detach();
		}
		super.setVisible(visible);
	}

	/** First time: along the bottom of the main window. */
	private boolean mPlaced;

	private void placeBelowMap() {
		if (mPlaced) {
			return;
		}
		mPlaced = true;
		Rectangle frame = mController.getFrame().getJFrame().getBounds();
		int width = Math.min(Math.max(600, frame.width - 80), 1200);
		int height = Math.min(340, Math.max(220, frame.height / 3));
		setBounds(frame.x + (frame.width - width) / 2, frame.y + frame.height
				- height - 40, width, height);
	}

	/** Follows the current map and its selection. */
	private void attach() {
		detach();
		mMap = mController.getMap();
		if (mMap instanceof TreeModel) {
			((TreeModel) mMap).addTreeModelListener(mTreeListener);
		}
		if (mMap != null) {
			registry().addAttributesListener(mRegistryListener);
		}
		mListened = mController.getModeController();
		if (mListened != null) {
			mListened.registerNodeSelectionListener(mSelection, false);
		}
		String name = mMap != null && mController.getMapModule() != null ? mController
				.getMapModule().getDisplayName() : "";
		setTitle(mController.getResourceString("property_table")
				+ (name.isEmpty() ? "" : " — " + name));
		mFocus = mListened != null ? mListened.getSelected() : null;
		refresh();
		if (mFocus != null) {
			selectRow(mFocus);
		}
	}

	private void detach() {
		if (mMap instanceof TreeModel) {
			((TreeModel) mMap).removeTreeModelListener(mTreeListener);
		}
		if (mMap != null) {
			registry().removeAttributesListener(mRegistryListener);
		}
		if (mListened != null) {
			mListened.deregisterNodeSelectionListener(mSelection);
		}
		for (NodeAttributeTableModel m : mObserved) {
			m.removeTableModelListener(mNodeListener);
		}
		mObserved.clear();
		mAdded.clear();
		mMap = null;
		mFocus = null;
		mListened = null;
	}

	private AttributeRegistry registry() {
		return mMap.getRegistry().getAttributes();
	}

	private void scheduleRefresh() {
		mRefresh.restart();
	}

	// ------------------------------------------------------------------
	// content

	/** Reads the nodes and property names again and keeps sort/selection. */
	private void refresh() {
		MindMapNode selected = selectedNode();
		for (NodeAttributeTableModel m : mObserved) {
			m.removeTableModelListener(mNodeListener);
		}
		mObserved.clear();

		List<MindMapNode> nodes = new ArrayList<>();
		Set<String> names = new LinkedHashSet<>();
		if (mMap != null) {
			boolean branch = mBranch.isSelected() && inMap(mFocus);
			collect(branch ? mFocus : mMap.getRootNode(), nodes, names);
			if (branch) {
				// only the properties used in the branch, and new ones
				names.addAll(mAdded);
			} else {
				// properties known in the map without values yet come last
				AttributeRegistry registry = registry();
				for (int i = 0; i < registry.size(); i++) {
					if (!MapSettings.isSetting(registry.getKey(i))) {
						names.add(registry.getKey(i).toString());
					}
				}
			}
		}
		List<String> columns = new ArrayList<>(names);
		boolean structure = !columns.equals(mModel.mColumns);
		rememberWidths();
		List<? extends RowSorter.SortKey> keys = mSorter.getSortKeys();
		String sortedBy = keys.isEmpty() ? null : mModel.getColumnName(keys
				.get(0).getColumn());
		SortOrder order = keys.isEmpty() ? null : keys.get(0).getSortOrder();

		boolean sameRows = nodes.equals(mModel.mNodes);
		int leadColumn = mTable.getColumnModel().getSelectionModel()
				.getLeadSelectionIndex();
		mModel.mNodes = nodes;
		mModel.mColumns = columns;
		mSyncing = true;
		try {
			if (structure) {
				mModel.fireTableStructureChanged();
				configureSorter();
				applyWidths();
				int col = columns.indexOf(sortedBy) + 1;
				if (sortedBy != null && (col > 0 || sortedBy.equals(
						mModel.getColumnName(0)))) {
					List<RowSorter.SortKey> restored = new ArrayList<>();
					restored.add(new RowSorter.SortKey(col, order));
					mSorter.setSortKeys(restored);
				}
				applyFilter();
			} else if (sameRows) {
				// values only: keep selection and the cell being worked on
				if (!nodes.isEmpty()) {
					mModel.fireTableRowsUpdated(0, nodes.size() - 1);
				}
			} else {
				mModel.fireTableDataChanged();
			}
			if (selected != null && !(sameRows && !structure)) {
				selectRow(selected);
				if (leadColumn >= 0 && leadColumn < mTable.getColumnCount()) {
					mTable.getColumnModel().getSelectionModel()
							.setSelectionInterval(leadColumn, leadColumn);
				}
			}
		} finally {
			mSyncing = false;
		}
		updateCount();
	}

	/** True if the node is part of the current map (not deleted). */
	private boolean inMap(MindMapNode node) {
		while (node != null && node != mMap.getRootNode()) {
			node = node.getParentNode();
		}
		return node != null;
	}

	/** Nodes in map order (all, or those with properties). */
	private void collect(MindMapNode node, List<MindMapNode> nodes,
			Set<String> names) {
		NodeAttributeTableModel attributes = node.getAttributes();
		if (attributes != null) {
			attributes.addTableModelListener(mNodeListener);
			mObserved.add(attributes);
			int shown = 0;
			for (int row = 0; row < attributes.getRowCount(); row++) {
				String name = String.valueOf(attributes.getName(row));
				if (!MapSettings.isSetting(name)) {
					names.add(name);
					shown++;
				}
			}
			if (shown > 0 || mAllNodes.isSelected() || node == mFocus) {
				nodes.add(node);
			}
		}
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			collect((MindMapNode) it.next(), nodes, names);
		}
	}

	private void configureSorter() {
		for (int col = 1; col < mModel.getColumnCount(); col++) {
			final int c = col;
			mSorter.setComparator(col, (a, b) -> mModel.typeOf(c).compare(
					(String) a, (String) b));
		}
		mSorter.setComparator(0, (a, b) -> text((MindMapNode) a)
				.compareToIgnoreCase(text((MindMapNode) b)));
		mSorter.setSortsOnUpdates(false);
	}

	private void rememberWidths() {
		if (mModel.mColumns.isEmpty()) {
			// nothing shown yet: keep the defaults
			return;
		}
		for (int i = 0; i < mTable.getColumnCount(); i++) {
			TableColumn column = mTable.getColumnModel().getColumn(i);
			mWidths.put(mModel.getColumnName(column.getModelIndex()), column
					.getWidth());
		}
	}

	private void applyWidths() {
		for (int i = 0; i < mTable.getColumnCount(); i++) {
			TableColumn column = mTable.getColumnModel().getColumn(i);
			int col = column.getModelIndex();
			Integer w = mWidths.get(mModel.getColumnName(col));
			column.setPreferredWidth(w != null ? w.intValue() : (col == 0 ? 220
					: 130));
		}
	}

	private void applyFilter() {
		final String text = mFilter.getText().trim().toLowerCase(Locale.ROOT);
		boolean was = mSyncing;
		// rows hidden by the filter do not move the map selection
		mSyncing = true;
		try {
			setFilter(text);
		} finally {
			mSyncing = was;
		}
		updateCount();
	}

	private void setFilter(final String text) {
		if (text.isEmpty()) {
			mSorter.setRowFilter(null);
		} else {
			mSorter.setRowFilter(new RowFilter<Model, Integer>() {
				public boolean include(
						Entry<? extends Model, ? extends Integer> entry) {
					int row = entry.getIdentifier().intValue();
					for (int col = 0; col < mModel.getColumnCount(); col++) {
						String shown = mModel.shown(row, col);
						if (shown.toLowerCase(Locale.ROOT).contains(text)) {
							return true;
						}
					}
					return false;
				}
			});
		}
	}

	private void updateCount() {
		mCount.setText(MessageFormat.format(mController
				.getResourceString("property_table_count"), Integer
				.valueOf(mTable.getRowCount()), Integer.valueOf(mModel
				.getRowCount())));
	}

	private static String text(MindMapNode node) {
		return node.getPlainTextContent().replaceAll("\\s+", " ").trim();
	}

	private static String path(MindMapNode node) {
		StringBuilder b = new StringBuilder();
		for (Object n : NodeNavigator.pathFromRoot(node)) {
			if (b.length() > 0) {
				b.append("  ›  ");
			}
			String t = text((MindMapNode) n);
			b.append(t.length() > 40 ? t.substring(0, 39) + "…" : t);
		}
		return b.toString();
	}

	// ------------------------------------------------------------------
	// selection

	private MindMapNode selectedNode() {
		int row = mTable.getSelectedRow();
		if (row < 0 || row >= mTable.getRowCount()) {
			return null;
		}
		return mModel.node(mTable.convertRowIndexToModel(row));
	}

	private void showSelectedNode() {
		MindMapNode node = selectedNode();
		if (node == null) {
			return;
		}
		final Component focused = getFocusOwner();
		mSyncing = true;
		try {
			NodeNavigator.reveal(mController, node);
			NodeNavigator.keepUnfolded();
		} finally {
			mSyncing = false;
		}
		if (focused != null) {
			// showing the node may focus the map; keep typing here
			javax.swing.SwingUtilities.invokeLater(() -> {
				if (!isActive()) {
					toFront();
				}
				focused.requestFocusInWindow();
			});
		}
	}

	private void selectRow(MindMapNode node) {
		int index = mModel.mNodes.indexOf(node);
		if (index < 0) {
			return;
		}
		int view = mTable.convertRowIndexToView(index);
		if (view < 0) {
			return;
		}
		boolean was = mSyncing;
		mSyncing = true;
		try {
			mTable.getSelectionModel().setSelectionInterval(view, view);
			mTable.scrollRectToVisible(mTable.getCellRect(view, 0, true));
		} finally {
			mSyncing = was;
		}
	}

	// ------------------------------------------------------------------
	// editing

	private void maybeTypeMenu(MouseEvent e) {
		if (!e.isPopupTrigger() || mMap == null) {
			return;
		}
		int col = mTable.convertColumnIndexToModel(mTable.getTableHeader()
				.columnAtPoint(e.getPoint()));
		if (col <= 0) {
			return;
		}
		final AttributeRegistryElement element = registry().getElement(
				mModel.getColumnName(col));
		PropertiesPanel.typeMenu(mController, element, t -> {
			PropertiesPanel.applyType(mMap, element, t);
			configureSorter();
			mModel.fireTableDataChanged();
		}).show(mTable.getTableHeader(), e.getX(), e.getY());
	}

	private void addColumn() {
		if (mMap == null || mMap.isReadOnly()) {
			return;
		}
		String name = JOptionPane.showInputDialog(this,
				mController.getResourceString("property_table_new_name"));
		if (name == null || name.trim().isEmpty()) {
			return;
		}
		name = name.trim();
		if (!registry().containsElement(name)) {
			registry().getAttributeController().performRegistryAttribute(name);
		}
		mAdded.add(name);
		refresh();
		int col = mModel.mColumns.indexOf(name) + 1;
		if (col > 0) {
			int view = mTable.convertColumnIndexToView(col);
			mTable.scrollRectToVisible(mTable.getCellRect(Math.max(0,
					mTable.getSelectedRow()), view, true));
		}
	}

	private TableCellEditor editorFor(int col) {
		if (col <= 0) {
			return null;
		}
		final PropertyType type = mModel.typeOf(col);
		switch (type) {
		case CHECKBOX: {
			JCheckBox box = new JCheckBox();
			box.setHorizontalAlignment(SwingConstants.CENTER);
			return new DefaultCellEditor(box) {
				public Component getTableCellEditorComponent(JTable table,
						Object value, boolean isSelected, int row, int column) {
					Boolean b = PropertyType.bool((String) value);
					return super.getTableCellEditorComponent(table, Boolean
							.valueOf(b != null && b.booleanValue()),
							isSelected, row, column);
				}

				public Object getCellEditorValue() {
					return super.getCellEditorValue().toString();
				}
			};
		}
		case CHOICE: {
			JComboBox<Object> combo = new JComboBox<>();
			combo.setEditable(true);
			AttributeRegistryElement element = registry().getElement(
					mModel.getColumnName(col));
			if (element != null) {
				for (int i = 0; i < element.getValues().getSize(); i++) {
					combo.addItem(element.getValues().getElementAt(i));
				}
			}
			return new DefaultCellEditor(combo);
		}
		default: {
			final JTextField field = new ShortcutSafeTextField();
			if (type == PropertyType.NUMBER) {
				field.setHorizontalAlignment(JTextField.RIGHT);
			}
			if (type == PropertyType.DATE) {
				field.putClientProperty("JTextField.placeholderText",
						"yyyy-mm-dd");
			}
			field.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
			return new DefaultCellEditor(field) {
				public boolean stopCellEditing() {
					if (!type.accepts(field.getText())) {
						field.putClientProperty("JComponent.outline", "error");
						field.setBorder(BorderFactory.createLineBorder(
								UIManager.getColor("Component.error.focusedBorderColor") != null ? UIManager
										.getColor("Component.error.focusedBorderColor")
										: java.awt.Color.RED));
						return false;
					}
					field.setBorder(BorderFactory.createEmptyBorder(0, 4, 0,
							4));
					return super.stopCellEditing();
				}
			};
		}
		}
	}

	/** Undo/redo, Ctrl+F for the filter, Escape closes. */
	private void bindKeys() {
		bind(KeyStroke.getKeyStroke(KeyEvent.VK_Z, KeyEvent.CTRL_DOWN_MASK),
				"fm-undo", new ModeControllerKey("undo"));
		bind(KeyStroke.getKeyStroke(KeyEvent.VK_Y, KeyEvent.CTRL_DOWN_MASK),
				"fm-redo", new ModeControllerKey("redo"));
		bind(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK),
				"fm-filter", new AbstractAction() {
					public void actionPerformed(ActionEvent e) {
						mFilter.requestFocusInWindow();
						mFilter.selectAll();
					}
				});
		// Space flips a yes/no cell
		bind(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "fm-toggle",
				new AbstractAction() {
					public void actionPerformed(ActionEvent e) {
						toggleCheckbox();
					}
				});
		JComponent root = getRootPane();
		root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(
				KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "fm-close");
		root.getActionMap().put("fm-close", new AbstractAction() {
			public void actionPerformed(ActionEvent e) {
				if (mTable.isEditing()) {
					mTable.getCellEditor().cancelCellEditing();
				} else {
					setVisible(false);
					mController.obtainFocusForSelected();
				}
			}
		});
	}

	/**
	 * Binds a key in the whole window. The table gets the binding too, as it
	 * would otherwise start editing a cell with that key.
	 */
	private void bind(KeyStroke key, String name, Action action) {
		if (key.getModifiers() != 0) {
			JComponent root = getRootPane();
			root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, name);
			root.getActionMap().put(name, action);
		}
		mTable.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
				key, name);
		mTable.getActionMap().put(name, action);
	}

	private void toggleCheckbox() {
		int row = mTable.getSelectedRow();
		int column = mTable.getColumnModel().getSelectionModel()
				.getLeadSelectionIndex();
		if (row < 0 || column < 0 || mTable.isEditing()) {
			return;
		}
		int col = mTable.convertColumnIndexToModel(column);
		int modelRow = mTable.convertRowIndexToModel(row);
		if (col > 0 && mModel.typeOf(col) == PropertyType.CHECKBOX
				&& mModel.isCellEditable(modelRow, col)) {
			Boolean b = PropertyType.bool((String) mModel.getValueAt(modelRow,
					col));
			mModel.setValueAt(Boolean.toString(b == null || !b.booleanValue()),
					modelRow, col);
		}
	}

	/** Runs the undo or redo action of the current map's mode. */
	private class ModeControllerKey extends AbstractAction {
		private final String mField;

		ModeControllerKey(String field) {
			mField = field;
		}

		public void actionPerformed(ActionEvent e) {
			if (mTable.isEditing()) {
				return;
			}
			ModeController mc = mController.getModeController();
			if (mc == null) {
				return;
			}
			try {
				Object action = mc.getClass().getField(mField).get(mc);
				if (action instanceof Action) {
					((Action) action).actionPerformed(e);
				}
			} catch (Exception ex) {
				// mode without undo
			}
		}
	}

	/** Stores a cell value: changes, adds or removes the node's property. */
	private void store(MindMapNode node, String name, PropertyType type,
			Object input) {
		String value = type.normalize(input == null ? "" : input.toString());
		// a node without properties shares an empty table: give it its own
		node.createAttributeTableModel();
		NodeAttributeTableModel attributes = node.getAttributes();
		int row = -1;
		for (int i = 0; i < attributes.getRowCount(); i++) {
			if (name.equals(attributes.getName(i))) {
				row = i;
				break;
			}
		}
		if (row >= 0) {
			if (value.isEmpty()) {
				attributes.getAttributeController().performRemoveRow(
						attributes, row);
			} else if (!value.equals(attributes.getValue(row))) {
				attributes.setValueAt(value, row, 1);
			}
		} else if (!value.isEmpty()) {
			attributes.getAttributeController().performInsertRow(attributes,
					attributes.getRowCount(), name, value);
		}
	}

	// ------------------------------------------------------------------
	// table model and renderers

	private class Model extends AbstractTableModel {
		List<MindMapNode> mNodes = new ArrayList<>();
		List<String> mColumns = new ArrayList<>();

		public int getRowCount() {
			return mNodes.size();
		}

		public int getColumnCount() {
			return 1 + mColumns.size();
		}

		public String getColumnName(int col) {
			return col == 0 ? mController
					.getResourceString("property_table_node") : mColumns
					.get(col - 1);
		}

		MindMapNode node(int row) {
			return mNodes.get(row);
		}

		PropertyType typeOf(int col) {
			if (col <= 0 || mMap == null) {
				return PropertyType.TEXT;
			}
			AttributeRegistryElement element = registry().getElement(
					getColumnName(col));
			return element != null ? element.getType() : PropertyType.TEXT;
		}

		/** The node's value, or the total below it (number properties). */
		public Object getValueAt(int row, int col) {
			MindMapNode node = mNodes.get(row);
			if (col == 0) {
				return node;
			}
			String name = mColumns.get(col - 1);
			String own = PropertyTotals.own(node, name);
			if (own != null) {
				return own;
			}
			String total = total(row, col);
			return total != null ? total : "";
		}

		/** Total of the nodes below, if the cell shows one; else null. */
		String total(int row, int col) {
			if (col <= 0 || mMap == null) {
				return null;
			}
			String name = mColumns.get(col - 1);
			MindMapNode node = mNodes.get(row);
			if (!PropertyTotals.sums(registry().getElement(name))
					|| PropertyTotals.own(node, name) != null) {
				return null;
			}
			java.math.BigDecimal sum = PropertyTotals.total(node, name);
			return sum == null ? null : PropertyTotals.plain(sum);
		}

		/** The text shown in a cell. */
		String shown(int row, int col) {
			Object v = getValueAt(row, col);
			if (col == 0) {
				return text((MindMapNode) v);
			}
			String shown = typeOf(col).display((String) v, Locale.getDefault());
			return total(row, col) != null ? "Σ " + shown : shown;
		}

		public boolean isCellEditable(int row, int col) {
			return col > 0 && mMap != null && !mMap.isReadOnly();
		}

		public void setValueAt(Object value, int row, int col) {
			if (col > 0 && row < mNodes.size()) {
				String total = total(row, col);
				if (total != null && value != null
						&& typeOf(col).normalize(value.toString()).equals(total)) {
					// the total was not changed: keep computing it
					return;
				}
				store(mNodes.get(row), getColumnName(col), typeOf(col), value);
			}
		}
	}

	private final DefaultTableCellRenderer mRenderer = new DefaultTableCellRenderer() {
		public Component getTableCellRendererComponent(JTable table,
				Object value, boolean isSelected, boolean hasFocus, int row,
				int column) {
			int col = table.convertColumnIndexToModel(column);
			int modelRow = table.convertRowIndexToModel(row);
			String shown = mModel.shown(modelRow, col);
			// forget the color of the previous cell
			setForeground(null);
			super.getTableCellRendererComponent(table, shown, isSelected,
					hasFocus, row, column);
			PropertyType type = mModel.typeOf(col);
			setHorizontalAlignment(type == PropertyType.NUMBER ? RIGHT : LEFT);
			// totals of the nodes below: lighter and in italics
			boolean computed = mModel.total(modelRow, col) != null;
			setFont(table.getFont().deriveFont(
					computed ? java.awt.Font.ITALIC : java.awt.Font.PLAIN));
			if (computed && !isSelected) {
				java.awt.Color dim = UIManager
						.getColor("Label.disabledForeground");
				if (dim != null) {
					setForeground(dim);
				}
			}
			if (col == 0) {
				// indent by depth, so the outline stays readable
				int depth = NodeNavigator.pathFromRoot(mModel.node(modelRow))
						.size() - 1;
				setBorder(BorderFactory.createEmptyBorder(0,
						6 + 12 * Math.min(depth, 8), 0, 6));
			} else {
				setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
			}
			return this;
		}
	};

	private final TableCellRenderer mCheckRenderer = new TableCellRenderer() {
		private final JCheckBox mBox = new JCheckBox();
		{
			mBox.setHorizontalAlignment(SwingConstants.CENTER);
			mBox.setBorderPainted(false);
		}

		public Component getTableCellRendererComponent(JTable table,
				Object value, boolean isSelected, boolean hasFocus, int row,
				int column) {
			Boolean b = PropertyType.bool((String) value);
			mBox.setSelected(b != null && b.booleanValue());
			mBox.setOpaque(true);
			mBox.setBackground(isSelected ? table.getSelectionBackground()
					: table.getBackground());
			return mBox;
		}
	};
}
