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

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

import freebranch.controller.Controller;
import freebranch.modes.mindmapmode.MindMapController;

/**
 * The host of a shared map: accepts guests (who must know the password),
 * puts every edit in one order (a sequence number) and sends it to all,
 * announces the share on the local network and regularly sends a
 * fingerprint of the map so guests can tell when their copy drifted.
 */
public final class LanHost extends LanSession {

	public static final int FIRST_PORT = 47701;
	/** 2: sealed messages bound to session, direction and number. */
	static final String PROTOCOL = "2";

	private final ServerSocket mServer;
	private final byte[] mSalt = LanCrypto.random(LanCrypto.SALT_LENGTH);
	private final LanCrypto mCrypto;
	private final String mShareId = Long.toHexString(new java.util.Random()
			.nextLong());
	private final String mTitle;
	private final List<LanConnection> mGuests = new CopyOnWriteArrayList<>();
	private final LanAttempts mAttempts = new LanAttempts();
	/** The address the share listens on (one network). */
	private final java.net.InetAddress mAddress;
	private Runnable mStopAnnouncing;
	private final Timer mCheck;
	private long mSeq;
	private int mNextColor = 1;
	private volatile boolean mStopped;

	/** True if the map has encrypted nodes (guests need the map password). */
	private final boolean mEncrypted;

	/**
	 * Starts sharing the controller's map (EDT). For a map with encrypted
	 * nodes, mapPassword is their password; they must all be unlocked. It
	 * is part of the session key, and guests unlock their copy with it.
	 * The share listens only on pAddress (one network of this computer);
	 * with pAnnounce it is also announced on that network.
	 */
	public LanHost(MindMapController controller, String myName,
			char[] password, char[] mapPassword, String title,
			java.net.InetAddress pAddress, boolean pAnnounce) throws Exception {
		super(controller.getController(), freebranch.main.InstanceId.get(),
				myName);
		mTitle = title;
		mEncrypted = mapPassword != null;
		char[] secret = LanCrypto.secret(password, mapPassword);
		try {
			mCrypto = new LanCrypto(secret, mSalt);
		} finally {
			Arrays.fill(secret, '\u0000');
		}
		mServer = openServer(pAddress);
		mAddress = mServer.getInetAddress();
		mPeople.put(mMyId, new Person(mMyId, myName, LanSession.COLORS[0]
				.getRGB(), true));
		bind(controller);
		if (pAnnounce) {
			mStopAnnouncing = LanDiscovery.announce(mShareId, title, myName,
					getPort(), mAddress);
		}
		Thread.ofVirtual().name("lan-accept").start(this::acceptLoop);
		mCheck = new Timer(5000, e -> sendCheck());
		mCheck.start();
	}

	/**
	 * The listening socket on pAddress, on the first free port from
	 * FIRST_PORT. The system property freebranch.lan.bind replaces the
	 * address (tests use 127.0.0.1: no firewall question, no other
	 * computer).
	 */
	private static ServerSocket openServer(java.net.InetAddress pAddress)
			throws IOException {
		String bind = System.getProperty("freebranch.lan.bind");
		java.net.InetAddress address = bind != null ? java.net.InetAddress
				.getByName(bind) : pAddress;
		if (address == null || address.isAnyLocalAddress()) {
			throw new IOException("no network chosen");
		}
		String fixed = System.getProperty("freebranch.lan.port");
		if (fixed != null) {
			// tests: a port of their own
			return new ServerSocket(Integer.parseInt(fixed), 50, address);
		}
		for (int port = FIRST_PORT; port < FIRST_PORT + 20; port++) {
			try {
				return new ServerSocket(port, 50, address);
			} catch (IOException e) {
				// in use: try the next
			}
		}
		return new ServerSocket(0, 50, address);
	}

	public int getPort() {
		return mServer.getLocalPort();
	}

	public String invitationCode() {
		return LanDiscovery.invitationCode(mAddress, getPort());
	}

	public boolean isHost() {
		return true;
	}

	/** Whether the share is announced on its network. */
	public boolean isAnnounced() {
		return mStopAnnouncing != null;
	}

	// ------------------------------------------------------------------
	// guests joining (accept thread, one virtual thread per guest)

	private void acceptLoop() {
		while (!mStopped) {
			try {
				Socket socket = mServer.accept();
				Thread.ofVirtual().name("lan-join").start(() -> handshake(
						socket));
			} catch (IOException e) {
				if (!mStopped) {
					freebranch.main.Resources.getInstance().logException(e);
				}
				return;
			}
		}
	}

	private void handshake(Socket socket) {
		LanConnection c = null;
		java.net.InetAddress from = socket.getInetAddress();
		if (!mAttempts.begin(from)) {
			// too many wrong passwords from there: refused for a while
			try {
				socket.close();
			} catch (IOException e) {
				// closed
			}
			return;
		}
		try {
			// the guest of an encrypted map types the map password first
			socket.setSoTimeout(mEncrypted ? 180000 : 20000);
			c = new LanConnection(socket);
			byte[] challenge = LanCrypto.random(16);
			Base64.Encoder b64 = Base64.getEncoder();
			c.sendNow(new LanMessage(LanMessage.HELLO).put("protocol",
					PROTOCOL).put("salt", b64.encodeToString(mSalt)).put(
					"challenge", b64.encodeToString(challenge)).put(
					"encrypted", mEncrypted ? "1" : "0"), false);
			// the title is not sent in clear: only to those who join
			c.setCrypto(mCrypto, challenge, true);
			LanMessage join;
			try {
				join = c.readNow(false);
			} catch (java.security.GeneralSecurityException wrongPassword) {
				// slows down guessing; the attempts are counted in begin()
				Thread.sleep(1000);
				c.setCrypto(null, null, true);
				c.sendNow(new LanMessage(LanMessage.DENIED), false);
				c.close(null);
				return;
			}
			if (!LanMessage.JOIN.equals(join.type)
					|| !Arrays.equals(challenge, Base64.getDecoder().decode(
							join.get("challenge")))) {
				c.close(null);
				return;
			}
			socket.setSoTimeout(0);
			mAttempts.succeeded(from);
			final LanConnection connection = c;
			final String name = join.get("name").isEmpty() ? "?" : join
					.get("name");
			final String instance = join.get("id");
			// the snapshot and the order of edits belong to the Swing thread
			SwingUtilities.invokeAndWait(() -> welcome(connection, name,
					instance));
		} catch (Exception e) {
			if (c != null) {
				c.close(e);
			}
		}
	}

	/** Adds a guest and sends the map (EDT). */
	private void welcome(LanConnection c, String name, String instance) {
		if (mStopped || mMap == null) {
			c.close(null);
			return;
		}
		// the guest's own FreeBranch instance id (unique per running FreeBranch)
		String id = instance == null || instance.isEmpty() ? java.util.UUID
				.randomUUID().toString() : instance;
		if (mPeople.containsKey(id)) {
			// the same FreeBranch joining twice
			id = id + "-" + Long.toHexString(System.nanoTime());
		}
		int color = LanSession.COLORS[mNextColor++ % LanSession.COLORS.length]
				.getRGB();
		Person person = new Person(id, name, color, false);
		c.attachment = person;
		mPeople.put(id, person);
		try {
			// queued: written by the connection's own thread, in order
			// before any edit that follows
			java.util.Map<String, byte[]> files = new java.util.LinkedHashMap<>();
			String map = outgoing(mapXml(), files);
			c.send(attach(new LanMessage(LanMessage.WELCOME).put("id", id)
					.put("seq", mSeq).put("title", mTitle).put("map", map).put(
							"people", encodePeople(mPeople.values())), files));
		} catch (Exception e) {
			mPeople.remove(id);
			c.close(e);
			return;
		}
		mGuests.add(c);
		c.start(new LanConnection.Listener() {
			public void received(LanConnection connection, LanMessage message) {
				SwingUtilities.invokeLater(() -> fromGuest(connection, message));
			}

			public void closed(LanConnection connection, Exception cause) {
				SwingUtilities.invokeLater(() -> guestLeft(connection));
			}
		});
		peopleChanged();
		mMain.getFrame().out(java.text.MessageFormat.format(mMain
				.getResourceString("lan_joined"), name));
	}

	// ------------------------------------------------------------------
	// messages (EDT)

	private void fromGuest(LanConnection c, LanMessage m) {
		Person who = (Person) c.attachment;
		if (who == null || mStopped) {
			return;
		}
		switch (m.type) {
		case LanMessage.EDIT:
			if (apply(incoming(m.get("do"), m), incoming(m.get("undo"), m))) {
				// as sent (neutral picture names), with the pictures
				broadcast(copyFiles(m, new LanMessage(LanMessage.ACTION).put(
						"seq", ++mSeq).put("author", who.id).put("do",
						m.get("do")).put("undo", m.get("undo"))), null);
			}
			break;
		case LanMessage.PRESENCE:
			showPresence(who.id, m.get("node"));
			broadcast(new LanMessage(LanMessage.PRESENCE).put("id", who.id)
					.put("node", m.get("node")), c);
			break;
		case LanMessage.RESYNC:
			try {
				java.util.Map<String, byte[]> files = new java.util.LinkedHashMap<>();
				String map = outgoing(mapXml(), files);
				c.send(attach(new LanMessage(LanMessage.SNAPSHOT).put("seq",
						mSeq).put("map", map), files));
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
			break;
		case LanMessage.BYE:
			c.close(null);
			break;
		default:
		}
	}

	private void guestLeft(LanConnection c) {
		if (!mGuests.remove(c)) {
			return;
		}
		Person who = (Person) c.attachment;
		if (who != null && !mStopped) {
			showPresence(who.id, null);
			mPeople.remove(who.id);
			peopleChanged();
			mMain.getFrame().out(java.text.MessageFormat.format(mMain
					.getResourceString("lan_left"), who.name));
		}
	}

	private void peopleChanged() {
		broadcast(new LanMessage(LanMessage.PEOPLE).put("people",
				encodePeople(mPeople.values())), null);
		updateTitle();
	}

	private void broadcast(LanMessage m, LanConnection except) {
		for (LanConnection c : mGuests) {
			if (c != except) {
				c.send(m);
			}
		}
	}

	protected void localEdit(String doXml, String undoXml) {
		java.util.Map<String, byte[]> files = new java.util.LinkedHashMap<>();
		String d = outgoing(doXml, files), u = outgoing(undoXml, files);
		broadcast(attach(new LanMessage(LanMessage.ACTION).put("seq", ++mSeq)
				.put("author", mMyId).put("do", d).put("undo", u), files), null);
	}

	protected void selected(String nodeId) {
		broadcast(new LanMessage(LanMessage.PRESENCE).put("id", mMyId).put(
				"node", nodeId), null);
	}

	private void sendCheck() {
		if (mMap != null && !mGuests.isEmpty()) {
			broadcast(new LanMessage(LanMessage.CHECK).put("seq", mSeq).put(
					"hash", fingerprint()), null);
		}
	}

	// ------------------------------------------------------------------
	// ending

	public void leave() {
		if (mStopped) {
			return;
		}
		mStopped = true;
		markEnded();
		mCheck.stop();
		if (mStopAnnouncing != null) {
			mStopAnnouncing.run();
		}
		for (LanConnection c : mGuests) {
			c.send(new LanMessage(LanMessage.BYE));
			c.closeAfterSending();
		}
		mGuests.clear();
		try {
			mServer.close();
		} catch (IOException e) {
			// closed
		}
		mPeople.clear();
		unbind();
	}

	/** For tests and the dialog: how many guests are connected. */
	public int guestCount() {
		return mGuests.size();
	}

	Controller controller() {
		return mMain;
	}
}
