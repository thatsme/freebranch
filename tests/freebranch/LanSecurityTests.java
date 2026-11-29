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
package tests.freebranch;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicLong;

import junit.framework.TestCase;
import plugins.collaboration.lan.LanAttempts;
import plugins.collaboration.lan.LanConnection;
import plugins.collaboration.lan.LanCrypto;
import plugins.collaboration.lan.LanGuest;
import plugins.collaboration.lan.LanMessage;

/**
 * Shared maps: recorded messages cannot be replayed, reflected or moved to
 * another session; a host must prove the password; guessing is limited.
 */
public class LanSecurityTests extends TestCase {

	private static final byte[] SALT = "0123456789abcdef".getBytes();
	private static final byte[] SESSION = "session-one-0001".getBytes();
	private LanCrypto mCrypto;

	protected void setUp() throws Exception {
		mCrypto = new LanCrypto("password1".toCharArray(), SALT);
	}

	/** Two connected ends: [0] the LanConnection side, [1] the raw socket. */
	private static Object[] pair(ServerSocket server) throws Exception {
		Socket raw = new Socket(InetAddress.getLoopbackAddress(), server
				.getLocalPort());
		LanConnection c = new LanConnection(server.accept());
		return new Object[] { c, raw };
	}

	/** The raw frames a connection writes for the given messages. */
	private byte[][] record(byte[] session, boolean host, int count)
			throws Exception {
		try (ServerSocket server = new ServerSocket(0, 1, InetAddress
				.getLoopbackAddress())) {
			Object[] p = pair(server);
			LanConnection sender = (LanConnection) p[0];
			sender.setCrypto(mCrypto, session, host);
			DataInputStream in = new DataInputStream(((Socket) p[1])
					.getInputStream());
			byte[][] frames = new byte[count][];
			for (int i = 0; i < count; i++) {
				sender.sendNow(new LanMessage(LanMessage.ACTION).put("seq", i),
						true);
				byte[] frame = new byte[in.readInt()];
				in.readFully(frame);
				frames[i] = frame;
			}
			sender.close(null);
			((Socket) p[1]).close();
			return frames;
		}
	}

	/** Reads the frames, in this order, on a connection with this setup. */
	private void play(byte[] session, boolean host, byte[]... frames)
			throws Exception {
		try (ServerSocket server = new ServerSocket(0, 1, InetAddress
				.getLoopbackAddress())) {
			Object[] p = pair(server);
			LanConnection receiver = (LanConnection) p[0];
			receiver.setCrypto(mCrypto, session, host);
			DataOutputStream out = new DataOutputStream(((Socket) p[1])
					.getOutputStream());
			try {
				for (byte[] f : frames) {
					out.writeInt(f.length);
					out.write(f);
					out.flush();
					receiver.readNow(false);
				}
			} finally {
				receiver.close(null);
				((Socket) p[1]).close();
			}
		}
	}

	public void testFramesInOrderAreAccepted() throws Exception {
		byte[][] f = record(SESSION, false, 3);
		play(SESSION, true, f[0], f[1], f[2]);
	}

	public void testReplayIsRefused() throws Exception {
		byte[][] f = record(SESSION, false, 2);
		try {
			play(SESSION, true, f[0], f[0]);
			fail("a message played twice was accepted");
		} catch (GeneralSecurityException expected) {
		}
	}

	public void testReorderingIsRefused() throws Exception {
		byte[][] f = record(SESSION, false, 2);
		try {
			play(SESSION, true, f[1]);
			fail("a later message was accepted first");
		} catch (GeneralSecurityException expected) {
		}
	}

	public void testReflectionIsRefused() throws Exception {
		// a guest's message sent back to a guest
		byte[][] f = record(SESSION, false, 1);
		try {
			play(SESSION, false, f[0]);
			fail("a message was accepted by the side that sent it");
		} catch (GeneralSecurityException expected) {
		}
	}

	public void testOtherSessionIsRefused() throws Exception {
		byte[][] f = record(SESSION, false, 1);
		try {
			play("session-two-0002".getBytes(), true, f[0]);
			fail("a message of another session was accepted");
		} catch (GeneralSecurityException expected) {
		}
	}

	/**
	 * Someone who does not know the password poses as the host and sends a
	 * plain welcome (with a map): the guest refuses it.
	 */
	public void testPlainWelcomeIsRefused() throws Exception {
		try (ServerSocket fake = new ServerSocket(0, 1, InetAddress
				.getLoopbackAddress())) {
			Thread.ofVirtual().start(() -> {
				try (Socket s = fake.accept()) {
					LanConnection c = new LanConnection(s);
					java.util.Base64.Encoder b64 = java.util.Base64.getEncoder();
					c.sendNow(new LanMessage(LanMessage.HELLO).put("protocol",
							"2").put("salt", b64.encodeToString(SALT)).put(
							"challenge", b64.encodeToString(SESSION)).put(
							"encrypted", "0"), false);
					// the guest's join cannot be opened: answer in plain
					c.sendNow(new LanMessage(LanMessage.WELCOME).put("id",
							"x").put("seq", 0).put("title", "fake").put("map",
							"<map><node TEXT=\"planted\"/></map>"), false);
					Thread.sleep(2000);
				} catch (Exception e) {
					// done
				}
			});
			try {
				LanGuest.join(null, Collections.singletonList(
						new InetSocketAddress(InetAddress.getLoopbackAddress(),
								fake.getLocalPort())), "Guest", "password1"
						.toCharArray(), title -> null);
				fail("a plain welcome was accepted");
			} catch (LanGuest.JoinException expected) {
				assertEquals("lan_error_protocol", expected.key);
			}
		}
	}

	public void testGuessingIsLimited() throws Exception {
		AtomicLong now = new AtomicLong(1_000_000L);
		LanAttempts attempts = new LanAttempts(now::get);
		InetAddress a = InetAddress.getByName("192.0.2.10");
		InetAddress b = InetAddress.getByName("192.0.2.11");
		for (int i = 0; i < LanAttempts.MAX_TRIES; i++) {
			assertTrue("try " + i, attempts.begin(a));
		}
		assertFalse("blocked after the tries", attempts.begin(a));
		assertTrue("other computers are not blocked", attempts.begin(b));
		now.addAndGet(LanAttempts.FIRST_BLOCK + 1);
		for (int i = 0; i < LanAttempts.MAX_TRIES; i++) {
			assertTrue("after the block, try " + i, attempts.begin(a));
		}
		now.addAndGet(LanAttempts.FIRST_BLOCK + 1);
		assertFalse("the second block is longer", attempts.begin(a));
		now.addAndGet(LanAttempts.FIRST_BLOCK);
		assertTrue(attempts.begin(a));
	}

	public void testRightPasswordClearsTheCount() throws Exception {
		LanAttempts attempts = new LanAttempts(() -> 0L);
		InetAddress a = InetAddress.getByName("192.0.2.12");
		for (int i = 0; i < LanAttempts.MAX_TRIES - 1; i++) {
			attempts.begin(a);
		}
		attempts.succeeded(a);
		for (int i = 0; i < LanAttempts.MAX_TRIES; i++) {
			assertTrue(attempts.begin(a));
		}
	}
}
