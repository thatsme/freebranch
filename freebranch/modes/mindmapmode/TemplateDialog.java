/*FreeBranch - mind mapping software based on FreeMind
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

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

import freebranch.main.Tools;
import freebranch.modes.mindmapmode.Templates.Template;

/**
 * File > New from Template: the program's templates and the user's own as
 * cards with a preview; the chosen one becomes a new, untitled map.
 */
public class TemplateDialog extends JDialog {

	private static final int PREVIEW_W = 220;
	private static final int PREVIEW_H = 100;
	/** cards per row */
	private static final int COLUMNS = 3;

	private final MindMapController mController;
	private final JList<Template> mBuiltIn;
	private final JList<Template> mUser;
	private final DefaultListModel<Template> mUserModel = new DefaultListModel<>();
	private final JLabel mUserHint;
	private final JButton mCreate;
	private final JButton mDelete;
	private final Map<File, ImageIcon> mPreviews = new HashMap<>();

	public TemplateDialog(MindMapController pController) {
		super(pController.getFrame().getJFrame(), pController
				.getText("new_from_template_title"), true);
		mController = pController;
		mBuiltIn = cards(Templates.builtIn(pController.getFrame()));
		mUser = new JList<>(mUserModel);
		setUpCards(mUser);
		mUserHint = new JLabel(pController.getText("templates_mine_hint"));
		mUserHint.setForeground(UIManager.getColor("Label.disabledForeground"));
		reloadUser();

		JPanel content = new WidthTrackingPanel();
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
		content.add(heading(pController.getText("templates_builtin")));
		content.add(mBuiltIn);
		content.add(Box.createVerticalStrut(16));
		content.add(heading(pController.getText("templates_mine")));
		content.add(mUser);
		content.add(left(mUserHint));
		JScrollPane scroll = new JScrollPane(content);
		scroll.setBorder(null);
		scroll.getVerticalScrollBar().setUnitIncrement(24);

		mCreate = new JButton(pController.getText("templates_create"));
		mCreate.addActionListener(e -> create());
		mDelete = new JButton(pController.getText("templates_delete"));
		mDelete.addActionListener(e -> deleteSelected());
		JButton cancel = new JButton(pController.getText("cancel").replace("&",
				""));
		cancel.addActionListener(e -> dispose());
		JPanel buttons = new JPanel(new BorderLayout());
		JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
		rightButtons.add(cancel);
		rightButtons.add(mCreate);
		JPanel leftButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
		leftButtons.add(mDelete);
		buttons.add(leftButtons, BorderLayout.WEST);
		buttons.add(rightButtons, BorderLayout.EAST);

		getContentPane().add(scroll, BorderLayout.CENTER);
		getContentPane().add(buttons, BorderLayout.SOUTH);
		getRootPane().setDefaultButton(mCreate);
		getRootPane().registerKeyboardAction(e -> dispose(),
				KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
				JComponent.WHEN_IN_FOCUSED_WINDOW);

		// one selection over both lists
		mBuiltIn.addListSelectionListener(e -> {
			if (!mBuiltIn.isSelectionEmpty()) {
				mUser.clearSelection();
			}
			updateButtons();
		});
		mUser.addListSelectionListener(e -> {
			if (!mUser.isSelectionEmpty()) {
				mBuiltIn.clearSelection();
			}
			updateButtons();
		});
		if (mBuiltIn.getModel().getSize() > 0) {
			mBuiltIn.setSelectedIndex(0);
		}
		updateButtons();
		setSize(new Dimension(800, 620));
		setLocationRelativeTo(pController.getFrame().getJFrame());
	}

	/** The template that is selected, or null. */
	Template getSelected() {
		return mBuiltIn.isSelectionEmpty() ? mUser.getSelectedValue()
				: mBuiltIn.getSelectedValue();
	}

	private void updateButtons() {
		Template t = getSelected();
		mCreate.setEnabled(t != null);
		mDelete.setVisible(t != null && !t.builtIn);
	}

	void create() {
		Template t = getSelected();
		if (t == null) {
			return;
		}
		dispose();
		try {
			Templates.open(mController, t);
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
			mController.getController().errorMessage(e.getMessage());
		}
	}

	private void deleteSelected() {
		Template t = getSelected();
		if (t == null || t.builtIn) {
			return;
		}
		int answer = JOptionPane.showConfirmDialog(this, Tools
				.expandPlaceholders(mController.getText("template_delete_confirm"),
						t.title), getTitle(), JOptionPane.YES_NO_OPTION);
		if (answer == JOptionPane.YES_OPTION) {
			Templates.delete(t);
			reloadUser();
			updateButtons();
		}
	}

	private void reloadUser() {
		mUserModel.clear();
		for (Template t : Templates.user(mController.getFrame())) {
			mUserModel.addElement(t);
		}
		mUser.setVisibleRowCount(rows(mUserModel.size()));
		mUser.setVisible(!mUserModel.isEmpty());
		mUserHint.setVisible(mUserModel.isEmpty());
	}

	private JList<Template> cards(List<Template> pTemplates) {
		DefaultListModel<Template> model = new DefaultListModel<>();
		for (Template t : pTemplates) {
			model.addElement(t);
		}
		JList<Template> list = new JList<>(model);
		setUpCards(list);
		list.setVisibleRowCount(rows(model.size()));
		return list;
	}

	private void setUpCards(JList<Template> pList) {
		// a grid of COLUMNS cards per row (the list's row count is set to fit)
		pList.setLayoutOrientation(JList.HORIZONTAL_WRAP);
		pList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		pList.setCellRenderer(new CardRenderer());
		pList.setAlignmentX(Component.LEFT_ALIGNMENT);
		pList.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 2 && getSelected() != null) {
					create();
				}
			}
		});
	}

	private static int rows(int pCards) {
		return Math.max(1, (pCards + COLUMNS - 1) / COLUMNS);
	}

	private static JComponent heading(String pText) {
		JLabel label = new JLabel(pText);
		label.setFont(label.getFont().deriveFont(Font.BOLD,
				label.getFont().getSize2D() + 2f));
		label.setBorder(BorderFactory.createEmptyBorder(0, 2, 6, 0));
		return left(label);
	}

	private static JComponent left(JComponent pComponent) {
		pComponent.setAlignmentX(Component.LEFT_ALIGNMENT);
		return pComponent;
	}

	private ImageIcon preview(Template pTemplate) {
		return mPreviews.computeIfAbsent(pTemplate.map, f -> {
			BufferedImage image = new BufferedImage(PREVIEW_W, PREVIEW_H,
					BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = image.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
					RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.setColor(new Color(0xF3F4F6));
			g.fillRect(0, 0, PREVIEW_W, PREVIEW_H);
			try {
				BufferedImage source = pTemplate.preview == null ? null
						: ImageIO.read(pTemplate.preview);
				if (source != null) {
					double scale = Math.min((double) PREVIEW_W
							/ source.getWidth(), (double) PREVIEW_H
							/ source.getHeight());
					int w = (int) (source.getWidth() * scale);
					int h = (int) (source.getHeight() * scale);
					g.drawImage(source, (PREVIEW_W - w) / 2,
							(PREVIEW_H - h) / 2, w, h, null);
				}
			} catch (Exception e) {
				// no preview: the grey card stays
			}
			g.dispose();
			return new ImageIcon(image);
		});
	}

	/** A card: preview, title, description. */
	private class CardRenderer extends JPanel implements
			ListCellRenderer<Template> {
		private final JLabel mImage = new JLabel();
		private final JLabel mTitle = new JLabel();
		private final JLabel mText = new JLabel();

		CardRenderer() {
			setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
			mTitle.setFont(mTitle.getFont().deriveFont(Font.BOLD));
			mText.setForeground(UIManager.getColor("Label.disabledForeground"));
			mText.setVerticalAlignment(SwingConstants.TOP);
			for (JLabel l : new JLabel[] { mImage, mTitle, mText }) {
				l.setAlignmentX(Component.LEFT_ALIGNMENT);
				add(l);
			}
			setPreferredSize(new Dimension(PREVIEW_W + 16, PREVIEW_H + 92));
		}

		public Component getListCellRendererComponent(
				JList<? extends Template> pList, Template pValue, int pIndex,
				boolean pSelected, boolean pFocus) {
			mImage.setIcon(preview(pValue));
			mTitle.setText(pValue.title);
			mText.setText(wrap(pValue.description, mText.getFontMetrics(mText
					.getFont()), PREVIEW_W));
			Color selection = UIManager.getColor("List.selectionBackground");
			setBackground(pSelected && selection != null ? selection : pList
					.getBackground());
			Color fore = pSelected ? UIManager
					.getColor("List.selectionForeground") : null;
			mTitle.setForeground(fore != null ? fore : pList.getForeground());
			mText.setForeground(fore != null ? fore : UIManager
					.getColor("Label.disabledForeground"));
			setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
			setOpaque(true);
			return this;
		}
	}

	/**
	 * A panel as wide as the scroll pane's view, so that the card lists wrap
	 * into rows instead of growing to one long row.
	 */
	private static class WidthTrackingPanel extends JPanel implements
			Scrollable {
		public Dimension getPreferredScrollableViewportSize() {
			return getPreferredSize();
		}

		public int getScrollableUnitIncrement(java.awt.Rectangle r, int o,
				int d) {
			return 24;
		}

		public int getScrollableBlockIncrement(java.awt.Rectangle r, int o,
				int d) {
			return r.height;
		}

		public boolean getScrollableTracksViewportWidth() {
			return true;
		}

		public boolean getScrollableTracksViewportHeight() {
			return false;
		}
	}

	/** The text broken into lines no wider than pWidth (HTML). */
	static String wrap(String pText, java.awt.FontMetrics pMetrics, int pWidth) {
		StringBuilder html = new StringBuilder("<html>");
		StringBuilder line = new StringBuilder();
		for (String word : (pText == null ? "" : pText).split("\\s+")) {
			String candidate = line.length() == 0 ? word : line + " " + word;
			if (line.length() > 0 && pMetrics.stringWidth(candidate) > pWidth) {
				html.append(escape(line.toString())).append("<br>");
				line.setLength(0);
				line.append(word);
			} else {
				line.setLength(0);
				line.append(candidate);
			}
		}
		return html.append(escape(line.toString())).append("</html>").toString();
	}

	private static String escape(String s) {
		return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;");
	}
}
