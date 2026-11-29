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

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import junit.framework.TestCase;
import plugins.collaboration.lan.LanConnection;
import plugins.collaboration.lan.LanCrypto;
import plugins.collaboration.lan.LanDiscovery;
import plugins.collaboration.lan.LanMessage;

/** Shared maps on the local network: encryption, messages, connections. */
public class LanCollaborationTests extends TestCase {

	private static final byte[] SALT = "0123456789abcdef".getBytes();
	private static final byte[] SESSION = "session-challeng".getBytes();

	public void testEncryptionNeedsTheSamePassword() throws Exception {
		LanCrypto a = new LanCrypto("secret".toCharArray(), SALT);
		LanCrypto b = new LanCrypto("secret".toCharArray(), SALT);
		LanCrypto wrong = new LanCrypto("Secret".toCharArray(), SALT);
		byte[] sealed = a.seal("hello".getBytes("UTF-8"));
		assertEquals("hello", new String(b.open(sealed), "UTF-8"));
		try {
			wrong.open(sealed);
			fail("a wrong password must not open the message");
		} catch (java.security.GeneralSecurityException expected) {
		}
		// tampering is detected
		sealed[sealed.length - 1] ^= 1;
		try {
			b.open(sealed);
			fail("a changed message must be refused");
		} catch (java.security.GeneralSecurityException expected) {
		}
		// a fresh nonce each time
		assertFalse(java.util.Arrays.equals(a.seal(new byte[3]), a
				.seal(new byte[3])));
	}

	public void testEncryptedMapNeedsTheMapPasswordToo() throws Exception {
		char[] room = "room".toCharArray();
		char[] plain = LanCrypto.secret(room, null);
		assertTrue(java.util.Arrays.equals(room, plain));
		assertNotSame(room, plain);
		LanCrypto host = new LanCrypto(LanCrypto.secret(room, "map"
				.toCharArray()), SALT);
		LanCrypto guest = new LanCrypto(LanCrypto.secret(room, "map"
				.toCharArray()), SALT);
		LanCrypto roomOnly = new LanCrypto(plain, SALT);
		LanCrypto wrongMap = new LanCrypto(LanCrypto.secret(room, "Map"
				.toCharArray()), SALT);
		byte[] sealed = host.seal("edit".getBytes("UTF-8"));
		assertEquals("edit", new String(guest.open(sealed), "UTF-8"));
		for (LanCrypto other : new LanCrypto[] { roomOnly, wrongMap }) {
			try {
				other.open(sealed);
				fail("the room password alone must not open an encrypted map's session");
			} catch (java.security.GeneralSecurityException expected) {
			}
		}
		// the separator keeps "ab"+"c" and "a"+"bc" apart
		assertFalse(java.util.Arrays.equals(LanCrypto.secret("ab"
				.toCharArray(), "c".toCharArray()), LanCrypto.secret("a"
				.toCharArray(), "bc".toCharArray())));
	}

	public void testMessagesKeepTheirFields() throws Exception {
		StringBuilder big = new StringBuilder();
		for (int i = 0; i < 20000; i++) {
			big.append("Nœud ").append(i).append(" — Σ ");
		}
		LanMessage m = new LanMessage(LanMessage.ACTION).put("seq", 42).put(
				"do", big).put("empty", "");
		LanMessage back = LanMessage.decode(m.encode());
		assertEquals(LanMessage.ACTION, back.type);
		assertEquals(42, back.getLong("seq"));
		assertEquals(big.toString(), back.get("do"));
		assertEquals("", back.get("empty"));
		assertEquals("", back.get("missing"));
	}

	public void testEncryptedConnectionDeliversInOrderAndNoticesTheEnd()
			throws Exception {
		LanCrypto crypto = new LanCrypto("pw".toCharArray(), SALT);
		try (ServerSocket server = new ServerSocket(0, 1, InetAddress
				.getLoopbackAddress())) {
			Socket client = new Socket(InetAddress.getLoopbackAddress(), server
					.getLocalPort());
			Socket accepted = server.accept();
			LanConnection a = new LanConnection(client);
			LanConnection b = new LanConnection(accepted);
			// handshake: a plain hello, then everything sealed
			a.sendNow(new LanMessage(LanMessage.HELLO).put("salt", "x"), false);
			assertEquals(LanMessage.HELLO, b.readNow(true).type);
			a.setCrypto(crypto, SESSION, false);
			b.setCrypto(crypto, SESSION, true);
			final BlockingQueue<Object> got = new LinkedBlockingQueue<>();
			b.start(new LanConnection.Listener() {
				public void received(LanConnection c, LanMessage m) {
					got.add(m);
				}

				public void closed(LanConnection c, Exception cause) {
					got.add("closed");
				}
			});
			a.start(new LanConnection.Listener() {
				public void received(LanConnection c, LanMessage m) {
				}

				public void closed(LanConnection c, Exception cause) {
				}
			});
			for (int i = 0; i < 50; i++) {
				a.send(new LanMessage(LanMessage.ACTION).put("seq", i));
			}
			for (int i = 0; i < 50; i++) {
				LanMessage m = (LanMessage) got.poll(5, TimeUnit.SECONDS);
				assertNotNull("message " + i, m);
				assertEquals(i, m.getLong("seq"));
			}
			a.close(null);
			assertEquals("closed", got.poll(5, TimeUnit.SECONDS));
		}
	}

	public void testPlainMessagesAreRefusedOnceEncrypted() throws Exception {
		try (ServerSocket server = new ServerSocket(0, 1, InetAddress
				.getLoopbackAddress())) {
			Socket client = new Socket(InetAddress.getLoopbackAddress(), server
					.getLocalPort());
			LanConnection a = new LanConnection(client);
			LanConnection b = new LanConnection(server.accept());
			b.setCrypto(new LanCrypto("pw".toCharArray(), SALT), SESSION, true);
			a.sendNow(new LanMessage(LanMessage.EDIT), false);
			try {
				b.readNow(false);
				fail("a plain edit must be refused in an encrypted session");
			} catch (java.io.IOException expected) {
			}
			a.close(null);
			b.close(null);
		}
	}

	public void testInvitationCodes() {
		String code = LanDiscovery.invitationCode(InetAddress
				.getLoopbackAddress(), 47701);
		assertTrue(code, code.startsWith("FM1-"));
		List<InetSocketAddress> to = LanDiscovery.parseCode(code);
		// only the address the share listens on
		assertEquals(1, to.size());
		assertEquals(47701, to.get(0).getPort());
		assertEquals(InetAddress.getLoopbackAddress(), to.get(0).getAddress());
		List<InetSocketAddress> direct = LanDiscovery
				.parseCode("192.168.1.20:47702");
		assertEquals(1, direct.size());
		assertEquals(47702, direct.get(0).getPort());
		assertNull(LanDiscovery.parseCode("nonsense"));
	}
}
