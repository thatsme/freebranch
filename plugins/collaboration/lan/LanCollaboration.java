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

package plugins.collaboration.lan;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.net.InetSocketAddress;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import freebranch.controller.Controller;
import freebranch.main.Tools;
import freebranch.modes.mindmapmode.EncryptedNodes;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.modes.mindmapmode.hooks.MindMapHookAdapter;

/**
 * Tools > Collaboration: "Share this map on the network" (or, for a shared
 * map, who is connected and Stop) and "Join a shared map".
 */
public class LanCollaboration extends MindMapHookAdapter {

	static final String NAME_PROPERTY = "lan_display_name";

	public void startupMapHook() {
		super.startupMapHook();
		MindMapController mc = getMindMapController();
		if ("join".equals(getResourceString("command"))) {
			new JoinDialog(mc).setVisible(true);
			return;
		}
		LanSession session = LanSession.of(mc.getMap());
		if (session != null) {
			new SessionDialog(mc, session).setVisible(true);
		} else if (EncryptedNodes.anyLocked(mc.getMap().getRootNode())) {
			// every copy must have the same nodes: nothing may stay locked
			error(mc.getFrame().getJFrame(), mc.getController(),
					"lan_error_locked");
		} else {
			new ShareDialog(mc).setVisible(true);
		}
	}

	static String text(Controller c, String key) {
		return c.getResourceString(key);
	}

	static JDialog dialog(MindMapController mc, String titleKey) {
		JDialog d = new JDialog(mc.getFrame().getJFrame(), text(mc
				.getController(), titleKey), true);
		Tools.addEscapeActionToDialog(d);
		return d;
	}

	static JLabel hint(String text) {
		JLabel l = new JLabel("<html><body style='width:380px'>" + text
				+ "</body></html>");
		l.setForeground(UIManager.getColor("Label.disabledForeground"));
		return l;
	}

	static JPanel form() {
		JPanel p = new JPanel(new GridBagLayout());
		p.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));
		return p;
	}

	static void row(JPanel form, int y, String label, Component field) {
		GridBagConstraints c = new GridBagConstraints();
		c.gridy = y;
		c.anchor = GridBagConstraints.WEST;
		c.insets = new Insets(4, 0, 4, 10);
		if (label != null) {
			form.add(new JLabel(label), c);
		}
		c.gridx = 1;
		c.weightx = 1;
		c.fill = GridBagConstraints.HORIZONTAL;
		c.insets = new Insets(4, 0, 4, 0);
		if (label == null) {
			c.gridx = 0;
			c.gridwidth = 2;
		}
		form.add(field, c);
	}

	static JPanel buttons(JButton... buttons) {
		JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
		p.setBorder(BorderFactory.createEmptyBorder(8, 14, 14, 14));
		for (JButton b : buttons) {
			p.add(b);
		}
		return p;
	}

	static String storedName(MindMapController mc) {
		String n = mc.getFrame().getProperty(NAME_PROPERTY);
		return n == null ? "" : n;
	}

	// ------------------------------------------------------------------

	/** Share: your name, a password, Start. */
	static final class ShareDialog {
		private final JDialog mDialog;

		ShareDialog(final MindMapController mc) {
			final Controller c = mc.getController();
			mDialog = dialog(mc, "lan_share_title");
			final JTextField name = new JTextField(storedName(mc), 22);
			final JPasswordField password = new JPasswordField(22);
			// a map with encrypted nodes: their password is needed too
			final boolean encrypted = !EncryptedNodes.find(
					mc.getMap().getRootNode()).isEmpty();
			final JPasswordField mapPassword = new JPasswordField(22);
			// one network only, the one to other networks first
			final javax.swing.JComboBox<LanDiscovery.Network> network = new javax.swing.JComboBox<>(
					LanDiscovery.networks().toArray(new LanDiscovery.Network[0]));
			// off unless chosen: the title and the name go to everyone there
			final javax.swing.JCheckBox announce = new javax.swing.JCheckBox(
					text(c, "lan_announce"), false);
			JPanel form = form();
			int y = 0;
			row(form, y++, text(c, "lan_your_name"), name);
			row(form, y++, text(c, "lan_password"), password);
			if (encrypted) {
				row(form, y++, text(c, "lan_map_password"), mapPassword);
			}
			row(form, y++, text(c, "lan_network"), network);
			row(form, y++, null, announce);
			row(form, y++, null, hint(text(c, "lan_share_hint")));
			if (encrypted) {
				row(form, y++, null, hint(text(c, "lan_share_hint_encrypted")));
			}
			JButton start = new JButton(text(c, "lan_start"));
			JButton cancel = new JButton(text(c, "lan_cancel"));
			cancel.addActionListener(e -> mDialog.dispose());
			start.addActionListener(e -> {
				if (name.getText().trim().isEmpty()
						|| password.getPassword().length < 8) {
					error(mDialog, c, "lan_error_fields");
					return;
				}
				if (network.getSelectedItem() == null) {
					error(mDialog, c, "lan_error_network");
					return;
				}
				char[] mapPw = null;
				if (encrypted) {
					mapPw = mapPassword.getPassword();
					if (EncryptedNodes.anyLocked(mc.getMap().getRootNode())
							|| !EncryptedNodes.allAccept(mc.getMap()
									.getRootNode(), new StringBuffer(
									mapPw.length).append(mapPw))) {
						error(mDialog, c, "lan_error_map_password");
						return;
					}
				}
				mc.getFrame().setProperty(NAME_PROPERTY, name.getText().trim());
				try {
					LanHost host = new LanHost(mc, name.getText().trim(),
							password.getPassword(), mapPw, mapTitle(mc),
							((LanDiscovery.Network) network.getSelectedItem()).address,
							announce.isSelected());
					mDialog.dispose();
					new SessionDialog(mc, host).setVisible(true);
				} catch (Exception ex) {
					freebranch.main.Resources.getInstance().logException(ex);
					error(mDialog, c, "lan_error_share", ex
							.getLocalizedMessage());
				}
			});
			mDialog.getRootPane().setDefaultButton(start);
			mDialog.getContentPane().add(form, BorderLayout.CENTER);
			mDialog.getContentPane().add(buttons(cancel, start),
					BorderLayout.SOUTH);
			mDialog.pack();
			mDialog.setLocationRelativeTo(mc.getFrame().getJFrame());
		}

		void setVisible(boolean b) {
			mDialog.setVisible(b);
		}
	}

	static String mapTitle(MindMapController mc) {
		String t = mc.getMap().getRootNode().getPlainTextContent()
				.replaceAll("\\s+", " ").trim();
		if (mc.getMap().getFile() != null) {
			t = mc.getMap().getFile().getName().replaceFirst("\\.mm$", "");
		}
		return t.length() > 60 ? t.substring(0, 60) : t;
	}

	// ------------------------------------------------------------------

	/** A shared map: who is connected, the invitation code, Stop/Leave. */
	static final class SessionDialog {
		private final JDialog mDialog;

		SessionDialog(final MindMapController mc, final LanSession session) {
			final Controller c = mc.getController();
			mDialog = dialog(mc, "lan_session_title");
			JPanel form = form();
			DefaultListModel<LanSession.Person> people = new DefaultListModel<>();
			for (LanSession.Person p : session.people()) {
				people.addElement(p);
			}
			JList<LanSession.Person> list = new JList<>(people);
			list.setVisibleRowCount(Math.min(8, Math.max(3, people.size())));
			list.setCellRenderer(new DefaultListCellRenderer() {
				public Component getListCellRendererComponent(JList l,
						Object value, int index, boolean selected,
						boolean focus) {
					LanSession.Person p = (LanSession.Person) value;
					super.getListCellRendererComponent(l, p.name
							+ (p.host ? "  (" + text(c, "lan_host") + ")"
									: ""), index,
							selected, focus);
					setIcon(LanSession.dot(p.color));
					return this;
				}
			});
			row(form, 0, text(c, "lan_people"), new JScrollPane(list));
			int y = 1;
			if (session instanceof LanHost) {
				final String code = ((LanHost) session).invitationCode();
				JTextField codeField = new JTextField(code);
				codeField.setEditable(false);
				JButton copy = new JButton(text(c, "lan_copy"));
				copy.addActionListener(e -> Toolkit.getDefaultToolkit()
						.getSystemClipboard().setContents(
								new StringSelection(code), null));
				JPanel codeRow = new JPanel(new BorderLayout(6, 0));
				codeRow.add(codeField, BorderLayout.CENTER);
				codeRow.add(copy, BorderLayout.EAST);
				row(form, y++, text(c, "lan_code"), codeRow);
				row(form, y++, null, hint(text(c, ((LanHost) session)
						.isAnnounced() ? "lan_session_hint_host"
						: "lan_session_hint_host_hidden")));
			} else {
				row(form, y++, null, hint(text(c, "lan_session_hint_guest")));
			}
			JButton stop = new JButton(text(c,
					session.isHost() ? "lan_stop" : "lan_leave"));
			stop.addActionListener(e -> {
				session.leave();
				mDialog.dispose();
			});
			JButton close = new JButton(text(c, "lan_close"));
			close.addActionListener(e -> mDialog.dispose());
			mDialog.getRootPane().setDefaultButton(close);
			mDialog.getContentPane().add(form, BorderLayout.CENTER);
			mDialog.getContentPane().add(buttons(stop, close),
					BorderLayout.SOUTH);
			mDialog.pack();
			mDialog.setLocationRelativeTo(mc.getFrame().getJFrame());
		}

		void setVisible(boolean b) {
			mDialog.setVisible(b);
		}
	}

	// ------------------------------------------------------------------

	/** Join: shares found on the network or an invitation code. */
	static final class JoinDialog {
		private final JDialog mDialog;
		private Runnable mStopListening;

		JoinDialog(final MindMapController mc) {
			final Controller c = mc.getController();
			mDialog = dialog(mc, "lan_join_title");
			final DefaultListModel<Object> shares = new DefaultListModel<>();
			final String searching = text(c, "lan_searching");
			shares.addElement(searching);
			final JList<Object> list = new JList<>(shares);
			list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
			list.setVisibleRowCount(5);
			final JTextField code = new JTextField(22);
			code.putClientProperty("JTextField.placeholderText", text(c,
					"lan_code_placeholder"));
			final JTextField name = new JTextField(storedName(mc), 22);
			final JPasswordField password = new JPasswordField(22);
			JPanel form = form();
			row(form, 0, text(c, "lan_found"), new JScrollPane(list));
			row(form, 1, text(c, "lan_or_code"), code);
			row(form, 2, text(c, "lan_your_name"), name);
			row(form, 3, text(c, "lan_password"), password);
			final JLabel status = new JLabel(" ");
			status.setForeground(UIManager.getColor("Label.disabledForeground"));
			row(form, 4, null, status);

			mStopListening = LanDiscovery.listen(found -> SwingUtilities
					.invokeLater(() -> {
						Object selected = list.getSelectedValue();
						String selectedId = selected instanceof LanDiscovery.Share ? ((LanDiscovery.Share) selected).id
								: null;
						shares.clear();
						if (found.isEmpty()) {
							shares.addElement(searching);
						}
						for (LanDiscovery.Share s : found) {
							shares.addElement(s);
							if (s.id.equals(selectedId)) {
								list.setSelectedValue(s, false);
							}
						}
						if (list.getSelectedIndex() < 0 && !found.isEmpty()
								&& code.getText().trim().isEmpty()) {
							list.setSelectedIndex(0);
						}
					}));

			final JButton join = new JButton(text(c, "lan_join"));
			JButton cancel = new JButton(text(c, "lan_cancel"));
			cancel.addActionListener(e -> close());
			join.addActionListener(e -> {
				List<InetSocketAddress> to;
				if (!code.getText().trim().isEmpty()) {
					to = LanDiscovery.parseCode(code.getText());
					if (to == null) {
						error(mDialog, c, "lan_error_code");
						return;
					}
				} else if (list.getSelectedValue() instanceof LanDiscovery.Share) {
					LanDiscovery.Share s = (LanDiscovery.Share) list
							.getSelectedValue();
					to = Collections.singletonList(new InetSocketAddress(
							s.address, s.port));
				} else {
					error(mDialog, c, "lan_error_choose");
					return;
				}
				if (name.getText().trim().isEmpty()
						|| password.getPassword().length == 0) {
					error(mDialog, c, "lan_error_fields");
					return;
				}
				mc.getFrame().setProperty(NAME_PROPERTY, name.getText().trim());
				join.setEnabled(false);
				status.setText(text(c, "lan_connecting"));
				final List<InetSocketAddress> target = new ArrayList<>(to);
				final String myName = name.getText().trim();
				final char[] pw = password.getPassword();
				Thread.ofVirtual().start(() -> {
					try {
						LanGuest.join(c, target, myName, pw,
								title -> askMapPassword(c, title));
						SwingUtilities.invokeLater(this::close);
					} catch (LanGuest.JoinException ex) {
						freebranch.main.Resources.getInstance().logException(ex);
						SwingUtilities.invokeLater(() -> {
							join.setEnabled(true);
							status.setText(" ");
							error(mDialog, c, ex.key);
						});
					}
				});
			});
			mDialog.getRootPane().setDefaultButton(join);
			mDialog.getContentPane().add(form, BorderLayout.CENTER);
			mDialog.getContentPane().add(buttons(cancel, join),
					BorderLayout.SOUTH);
			mDialog.addWindowListener(new java.awt.event.WindowAdapter() {
				public void windowClosed(java.awt.event.WindowEvent e) {
					if (mStopListening != null) {
						mStopListening.run();
					}
				}
			});
			mDialog.pack();
			mDialog.setLocationRelativeTo(mc.getFrame().getJFrame());
		}

		/**
		 * Asks for the password of an encrypted shared map, on the Swing
		 * thread (called from the joining thread). Null: cancelled.
		 */
		private char[] askMapPassword(Controller c, String title) {
			final char[][] result = new char[1][];
			try {
				SwingUtilities.invokeAndWait(() -> {
					JPasswordField field = new JPasswordField(22);
					JPanel p = new JPanel(new BorderLayout(0, 6));
					// the host does not send the title before the password
					p.add(new JLabel(title == null || title.isEmpty() ? text(c,
							"lan_ask_map_password_untitled") : MessageFormat.format(
							text(c, "lan_ask_map_password"), title)),
							BorderLayout.NORTH);
					p.add(field, BorderLayout.CENTER);
					javax.swing.JOptionPane pane = new javax.swing.JOptionPane(p,
							javax.swing.JOptionPane.QUESTION_MESSAGE,
							javax.swing.JOptionPane.OK_CANCEL_OPTION);
					JDialog d = pane.createDialog(mDialog, text(c, "lan_menu"));
					d.addWindowFocusListener(new java.awt.event.WindowAdapter() {
						public void windowGainedFocus(java.awt.event.WindowEvent e) {
							field.requestFocusInWindow();
						}
					});
					d.setVisible(true);
					d.dispose();
					if (Integer.valueOf(javax.swing.JOptionPane.OK_OPTION).equals(
							pane.getValue())) {
						result[0] = field.getPassword();
					}
				});
			} catch (Exception e) {
				return null;
			}
			return result[0];
		}

		private void close() {
			if (mStopListening != null) {
				mStopListening.run();
				mStopListening = null;
			}
			mDialog.dispose();
		}

		void setVisible(boolean b) {
			mDialog.setVisible(b);
		}
	}

	static void error(Component parent, Controller c, String key,
			Object... args) {
		javax.swing.JOptionPane.showMessageDialog(parent, MessageFormat.format(
				text(c, key), args), text(c, "lan_menu"),
				javax.swing.JOptionPane.ERROR_MESSAGE);
	}
}
