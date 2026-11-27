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
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.time.temporal.WeekFields;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;

/**
 * A one-month date picker: month title with previous/next buttons and a
 * grid of days. Today has a ring, the chosen day is filled. Click a day or
 * use the arrow keys (Page Up/Down change the month) and Enter.
 */
public class DatePicker extends JPanel {

	/** Told when a day is picked (clicked, or Enter). */
	public interface Listener {
		void picked(LocalDate date);
	}

	private final Locale mLocale = Locale.getDefault();
	private final DayOfWeek mFirstDay = WeekFields.of(mLocale)
			.getFirstDayOfWeek();
	private final JLabel mTitle = new JLabel("", SwingConstants.CENTER);
	private final Grid mGrid = new Grid();
	private YearMonth mMonth;
	private LocalDate mDate;
	private Listener mListener;

	public DatePicker(LocalDate date) {
		super(new BorderLayout(0, 4));
		setOpaque(false);
		mDate = date != null ? date : LocalDate.now();
		mMonth = YearMonth.from(mDate);
		JButton previous = arrow("‹", -1);
		JButton next = arrow("›", 1);
		mTitle.setFont(mTitle.getFont().deriveFont(Font.BOLD));
		JPanel header = new JPanel(new BorderLayout());
		header.setOpaque(false);
		header.add(previous, BorderLayout.WEST);
		header.add(mTitle, BorderLayout.CENTER);
		header.add(next, BorderLayout.EAST);
		add(header, BorderLayout.NORTH);
		add(mGrid, BorderLayout.CENTER);
		update();
	}

	public void setListener(Listener listener) {
		mListener = listener;
	}

	public LocalDate getDate() {
		return mDate;
	}

	public void setDate(LocalDate date) {
		mDate = date;
		mMonth = YearMonth.from(date);
		update();
	}

	/** Lets the grid take the keyboard focus. */
	public void focusGrid() {
		mGrid.requestFocusInWindow();
	}

	private JButton arrow(String text, final int months) {
		JButton b = new JButton(text);
		b.putClientProperty("JButton.buttonType", "toolBarButton");
		b.setFocusable(false);
		b.setFont(b.getFont().deriveFont(b.getFont().getSize2D() + 3f));
		b.setForeground(UIManager.getColor("Label.foreground"));
		b.addActionListener(e -> {
			mMonth = mMonth.plusMonths(months);
			update();
		});
		return b;
	}

	private void update() {
		String month = mMonth.getMonth().getDisplayName(TextStyle.FULL_STANDALONE,
				mLocale);
		mTitle.setText(Character.toUpperCase(month.charAt(0))
				+ month.substring(1) + " " + mMonth.getYear());
		mGrid.repaint();
	}

	private void moveDays(int days) {
		mDate = mDate.plusDays(days);
		mMonth = YearMonth.from(mDate);
		update();
	}

	private void pick(LocalDate date) {
		mDate = date;
		mMonth = YearMonth.from(date);
		update();
		if (mListener != null) {
			mListener.picked(date);
		}
	}

	/** The days of the month, with leading/trailing days of the neighbors. */
	private final class Grid extends JComponent {
		private static final int COLUMNS = 7;
		private static final int ROWS = 6;

		Grid() {
			setFocusable(true);
			setBorder(BorderFactory.createEmptyBorder(0, 2, 2, 2));
			addMouseListener(new MouseAdapter() {
				public void mousePressed(MouseEvent e) {
					requestFocusInWindow();
					LocalDate date = dateAt(e.getX(), e.getY());
					if (date != null) {
						pick(date);
					}
				}
			});
			addKeyListener(new KeyAdapter() {
				public void keyPressed(KeyEvent e) {
					switch (e.getKeyCode()) {
					case KeyEvent.VK_LEFT:
						moveDays(-1);
						break;
					case KeyEvent.VK_RIGHT:
						moveDays(1);
						break;
					case KeyEvent.VK_UP:
						moveDays(-7);
						break;
					case KeyEvent.VK_DOWN:
						moveDays(7);
						break;
					case KeyEvent.VK_PAGE_UP:
						setDate(mDate.minusMonths(1));
						break;
					case KeyEvent.VK_PAGE_DOWN:
						setDate(mDate.plusMonths(1));
						break;
					case KeyEvent.VK_HOME:
						setDate(LocalDate.now());
						break;
					case KeyEvent.VK_ENTER:
						if (mListener == null) {
							return; // the window's default button
						}
						pick(mDate);
						break;
					default:
						return;
					}
					e.consume();
				}
			});
			addFocusListener(new java.awt.event.FocusAdapter() {
				public void focusGained(java.awt.event.FocusEvent e) {
					repaint();
				}

				public void focusLost(java.awt.event.FocusEvent e) {
					repaint();
				}
			});
		}

		private int cell() {
			return Math.round(30 * scale());
		}

		private float scale() {
			return getFont() == null ? 1f : getFont().getSize2D() / 13f;
		}

		public Dimension getPreferredSize() {
			int c = cell();
			FontMetrics fm = getFontMetrics(getFont());
			return new Dimension(COLUMNS * c + 4, fm.getHeight() + 6 + ROWS * c
					+ 2);
		}

		private LocalDate firstShown() {
			LocalDate first = mMonth.atDay(1);
			int offset = (first.getDayOfWeek().getValue() - mFirstDay
					.getValue() + 7) % 7;
			return first.minusDays(offset);
		}

		private int headerHeight() {
			return getFontMetrics(getFont()).getHeight() + 6;
		}

		private LocalDate dateAt(int x, int y) {
			int c = cell();
			int left = (getWidth() - COLUMNS * c) / 2;
			int col = (x - left) / c;
			int row = (y - headerHeight()) / c;
			if (x < left || y < headerHeight() || col >= COLUMNS
					|| row >= ROWS) {
				return null;
			}
			return firstShown().plusDays(row * COLUMNS + col);
		}

		protected void paintComponent(Graphics graphics) {
			Graphics2D g = (Graphics2D) graphics.create();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
					RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
					RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			Color text = UIManager.getColor("Label.foreground");
			Color dim = UIManager.getColor("Label.disabledForeground");
			Color accent = UIManager.getColor("Component.accentColor");
			if (accent == null) {
				accent = UIManager.getColor("List.selectionBackground");
			}
			if (text == null) {
				text = Color.BLACK;
			}
			if (dim == null) {
				dim = Color.GRAY;
			}
			int c = cell();
			int left = (getWidth() - COLUMNS * c) / 2;
			int top = headerHeight();
			Font font = getFont();
			g.setFont(font.deriveFont(font.getSize2D() - 1f));
			FontMetrics fm = g.getFontMetrics();
			for (int i = 0; i < COLUMNS; i++) {
				String name = mFirstDay.plus(i).getDisplayName(
						TextStyle.SHORT_STANDALONE, mLocale);
				name = name.length() > 2 ? name.substring(0, 2) : name;
				g.setColor(dim);
				g.drawString(name, left + i * c + (c - fm.stringWidth(name))
						/ 2, fm.getAscent() + 2);
			}
			g.setFont(font);
			fm = g.getFontMetrics();
			LocalDate today = LocalDate.now();
			LocalDate day = firstShown();
			for (int row = 0; row < ROWS; row++) {
				for (int col = 0; col < COLUMNS; col++, day = day.plusDays(1)) {
					int x = left + col * c, y = top + row * c;
					boolean chosen = day.equals(mDate);
					if (chosen) {
						g.setColor(accent);
						g.fillOval(x + 2, y + 2, c - 4, c - 4);
					} else if (day.equals(today)) {
						g.setColor(accent);
						g.drawOval(x + 2, y + 2, c - 5, c - 5);
					}
					if (chosen && isFocusOwner()) {
						g.setColor(accent.darker());
						g.drawOval(x + 1, y + 1, c - 3, c - 3);
					}
					String s = String.valueOf(day.getDayOfMonth());
					g.setColor(chosen ? Color.WHITE : day.getMonthValue() == mMonth
							.getMonthValue() ? text : dim);
					g.drawString(s, x + (c - fm.stringWidth(s)) / 2, y
							+ (c - fm.getHeight()) / 2 + fm.getAscent());
				}
			}
			g.dispose();
		}
	}
}
