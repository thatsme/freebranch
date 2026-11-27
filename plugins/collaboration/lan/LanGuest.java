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

import java.net.InetSocketAddress;
import java.net.Socket;
import java.text.MessageFormat;
import java.util.Base64;
import java.util.List;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import freebranch.controller.Controller;
import freebranch.modes.MindMap;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.view.MapModule;

/**
 * A guest of a shared map. Own edits are applied at once and sent to the
 * host; the host's ordered edits of the others are applied as they come.
 * When the host's fingerprint differs from the own copy twice in a row
 * (e.g. two people changed the same node at the same moment), the guest
 * asks for the host's map and replaces its copy.
 */
public final class LanGuest extends LanSession {

	/** Why joining did not work. */
	public static final class JoinException extends Exception {
		public final String key;

		JoinException(String key, Throwable cause) {
			super(key, cause);
			this.key = key;
		}
	}

	private LanConnection mConnection;
	private long mSeq;
	/** Own edits sent and not yet seen back from the host. */
	private int mPending;
	private int mMismatches;
	private String mTitle;

	private LanGuest(Controller main, String myId, String myName) {
		super(main, myId, myName);
	}

	/**
	 * Connects (on the calling, non-Swing thread), proves the password and
	 * opens the shared map (on the Swing thread). Throws JoinException with
	 * a text key for the user.
	 */
	public static LanGuest join(Controller main, List<InetSocketAddress> to,
			String myName, char[] password) throws JoinException {
		Socket socket = null;
		Exception last = null;
		for (InetSocketAddress a : to) {
			try {
				socket = new Socket();
				socket.connect(a, 4000);
				break;
			} catch (Exception e) {
				last = e;
				socket = null;
			}
		}
		if (socket == null) {
			throw new JoinException("lan_error_connect", last);
		}
		LanConnection c;
		LanMessage welcome;
		try {
			socket.setSoTimeout(60000);
			c = new LanConnection(socket);
			LanMessage hello = c.readNow(true);
			if (!LanMessage.HELLO.equals(hello.type)
					|| !LanHost.PROTOCOL.equals(hello.get("protocol"))) {
				c.close(null);
				throw new JoinException("lan_error_protocol", null);
			}
			Base64.Decoder b64 = Base64.getDecoder();
			c.setCrypto(new LanCrypto(password, b64.decode(hello.get("salt"))));
			c.sendNow(new LanMessage(LanMessage.JOIN).put("name", myName).put(
					"id", freebranch.main.InstanceId.get()).put("challenge",
					hello.get("challenge")), true);
			welcome = c.readNow(true);
			if (LanMessage.DENIED.equals(welcome.type)) {
				c.close(null);
				throw new JoinException("lan_error_password", null);
			}
			if (!LanMessage.WELCOME.equals(welcome.type)) {
				c.close(null);
				throw new JoinException("lan_error_protocol", null);
			}
			socket.setSoTimeout(0);
		} catch (JoinException e) {
			throw e;
		} catch (java.io.EOFException e) {
			// the host closed: most likely the password
			throw new JoinException("lan_error_password", e);
		} catch (Exception e) {
			throw new JoinException("lan_error_connect", e);
		}
		final LanGuest guest = new LanGuest(main, welcome.get("id"), myName);
		guest.mConnection = c;
		guest.mSeq = welcome.getLong("seq");
		guest.mTitle = welcome.get("title");
		final LanMessage w = welcome;
		final Exception[] failed = new Exception[1];
		try {
			SwingUtilities.invokeAndWait(() -> {
				try {
					MindMapController controller = guest.openMap(guest
							.incoming(w.get("map"), w), guest.mTitle);
					guest.setPeople(w.get("people"));
					guest.bind(controller);
				} catch (Exception e) {
					failed[0] = e;
				}
			});
		} catch (Exception e) {
			failed[0] = e;
		}
		if (failed[0] != null) {
			c.close(failed[0]);
			throw new JoinException("lan_error_open", failed[0]);
		}
		c.start(new LanConnection.Listener() {
			public void received(LanConnection connection, LanMessage message) {
				SwingUtilities.invokeLater(() -> guest.fromHost(message));
			}

			public void closed(LanConnection connection, Exception cause) {
				SwingUtilities.invokeLater(() -> guest.hostGone());
			}
		});
		return guest;
	}

	public boolean isHost() {
		return false;
	}

	public String title() {
		return mTitle;
	}

	// ------------------------------------------------------------------
	// messages from the host (EDT)

	private void fromHost(LanMessage m) {
		if (ended()) {
			return;
		}
		switch (m.type) {
		case LanMessage.ACTION:
			mSeq = m.getLong("seq");
			if (mMyId.equals(m.get("author"))) {
				// my own edit, back in the host's order: already applied
				mPending = Math.max(0, mPending - 1);
			} else {
				apply(incoming(m.get("do"), m), incoming(m.get("undo"), m));
			}
			break;
		case LanMessage.PEOPLE:
			setPeople(m.get("people"));
			break;
		case LanMessage.PRESENCE:
			showPresence(m.get("id"), m.get("node"));
			break;
		case LanMessage.CHECK:
			if (m.getLong("seq") == mSeq && mPending == 0) {
				if (m.get("hash").equals(fingerprint())) {
					mMismatches = 0;
				} else if (++mMismatches >= 2) {
					mMismatches = 0;
					mConnection.send(new LanMessage(LanMessage.RESYNC));
				}
			}
			break;
		case LanMessage.SNAPSHOT:
			replaceMap(incoming(m.get("map"), m), m.getLong("seq"));
			break;
		case LanMessage.BYE: {
			markEnded();
			mConnection.close(null);
			MindMapController controller = mController;
			detach();
			offerSave(controller, "lan_save_copy_host_ended", "lan_host_ended");
			break;
		}
		default:
		}
	}

	private void hostGone() {
		if (!ended()) {
			markEnded();
			MindMapController controller = mController;
			detach();
			offerSave(controller, "lan_save_copy_host_lost", "lan_host_lost");
		}
	}

	/**
	 * The session has ended: asks whether to save the own copy of the map
	 * (Save As), then keeps the received pictures next to the saved map.
	 * Without the map still open (it was closed, which ended the session)
	 * only the message is shown, if any.
	 */
	private void offerSave(final MindMapController controller,
			final String questionKey, final String messageKey) {
		SwingUtilities.invokeLater(() -> {
			MapModule module = null;
			if (controller != null) {
				for (Object o : mMain.getMapModuleManager()
						.getMapModuleVector()) {
					if (((MapModule) o).getModel() == controller.getMap()) {
						module = (MapModule) o;
					}
				}
			}
			if (module == null) {
				if (messageKey != null) {
					tell(messageKey);
				}
				return;
			}
			mMain.getMapModuleManager().changeToMapModule(module);
			int answer = JOptionPane.showConfirmDialog(mMain.getFrame()
					.getJFrame(), MessageFormat.format(mMain
					.getResourceString(questionKey), mTitle), mMain
					.getResourceString("lan_menu"), JOptionPane.YES_NO_OPTION,
					JOptionPane.QUESTION_MESSAGE);
			if (answer != JOptionPane.YES_OPTION || !controller.saveAs()) {
				return;
			}
			if (movePicturesNextToMap(controller) > 0) {
				controller.save();
			}
		});
	}

	/** The host's map replaces the own copy (EDT). */
	private void replaceMap(String xml, long seq) {
		MindMap old = mMap;
		mReplacing = true;
		try {
			unbind();
			MindMapController controller = openMap(xml, mTitle);
			closeMap(old);
			bind(controller);
			mSeq = seq;
			mPending = 0;
			mMain.getFrame().out(mMain.getResourceString("lan_resynced"));
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
		} finally {
			mReplacing = false;
		}
	}

	/** Keeps the map open as an ordinary unsaved map (EDT). */
	private void detach() {
		mPeople.clear();
		unbind();
	}

	protected void localEdit(String doXml, String undoXml) {
		mPending++;
		java.util.Map<String, byte[]> files = new java.util.LinkedHashMap<>();
		String d = outgoing(doXml, files), u = outgoing(undoXml, files);
		mConnection.send(attach(new LanMessage(LanMessage.EDIT).put("do", d)
				.put("undo", u), files));
	}

	protected void selected(String nodeId) {
		mConnection.send(new LanMessage(LanMessage.PRESENCE).put("node",
				nodeId));
	}

	public void leave() {
		if (ended()) {
			return;
		}
		markEnded();
		mConnection.send(new LanMessage(LanMessage.BYE));
		mConnection.closeAfterSending();
		MindMapController controller = mController;
		detach();
		offerSave(controller, "lan_save_copy_left", null);
	}
}
