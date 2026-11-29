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

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Finding shared maps on the local network. A host announces its share
 * every two seconds (UDP multicast and broadcast); the join dialog listens
 * and lists what it hears. An invitation code (the host's addresses and
 * port) works where announcements do not get through, e.g. over a VPN.
 */
public final class LanDiscovery {

	static final String GROUP = "239.255.77.77";
	static final int PORT = 47700;
	private static final String MAGIC = "FREEBRANCH-SHARE/1";
	private static final String CODE_PREFIX = "FM1-";

	/** A share heard on the network. */
	public static final class Share {
		public final String id;
		public final String title;
		public final String host;
		public final InetAddress address;
		public final int port;
		long seen;

		Share(String id, String title, String host, InetAddress address,
				int port) {
			this.id = id;
			this.title = title;
			this.host = host;
			this.address = address;
			this.port = port;
		}

		public String toString() {
			return title + "  (" + host + ")";
		}
	}

	private LanDiscovery() {
	}

	// ------------------------------------------------------------------
	// announcing

	/**
	 * Announces a share on the network of pFrom (the address the share
	 * listens on) until the returned handle is run.
	 */
	public static Runnable announce(String id, String title, String host,
			int port, final InetAddress pFrom) {
		final boolean[] running = { true };
		byte[] data = String.join("\n", MAGIC, id, clean(title), clean(host),
				Integer.toString(port)).getBytes(StandardCharsets.UTF_8);
		Thread.ofVirtual().name("lan-announce").start(() -> {
			// sent from that address only: the other networks hear nothing
			try (DatagramSocket socket = new DatagramSocket(
					new java.net.InetSocketAddress(pFrom, 0))) {
				socket.setBroadcast(true);
				InetAddress group = InetAddress.getByName(GROUP);
				InetAddress broadcast = InetAddress.getByName("255.255.255.255");
				while (running[0]) {
					for (InetAddress target : new InetAddress[] { group,
							broadcast }) {
						try {
							socket.send(new DatagramPacket(data, data.length,
									target, PORT));
						} catch (Exception e) {
							// no route for this one
						}
					}
					Thread.sleep(2000);
				}
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
		});
		return () -> running[0] = false;
	}

	private static String clean(String s) {
		return s == null ? "" : s.replace('\n', ' ').replace('\r', ' ');
	}

	// ------------------------------------------------------------------
	// listening

	/**
	 * Listens until stop() is called on the returned handle and reports the
	 * current list of shares (heard in the last 7 seconds) to the consumer,
	 * on the listener thread.
	 */
	public static Runnable listen(final Consumer<List<Share>> consumer) {
		final boolean[] running = { true };
		final Map<String, Share> shares = new LinkedHashMap<>();
		Thread.ofVirtual().name("lan-listen").start(() -> {
			try (MulticastSocket socket = new MulticastSocket(null)) {
				socket.setReuseAddress(true);
				socket.bind(new InetSocketAddress(PORT));
				try {
					socket.joinGroup(new InetSocketAddress(InetAddress
							.getByName(GROUP), 0), null);
				} catch (Exception e) {
					// broadcast still works
				}
				socket.setSoTimeout(1000);
				byte[] buffer = new byte[2048];
				while (running[0]) {
					try {
						DatagramPacket p = new DatagramPacket(buffer,
								buffer.length);
						socket.receive(p);
						Share s = parse(new String(p.getData(), 0,
								p.getLength(), StandardCharsets.UTF_8), p
								.getAddress());
						if (s != null) {
							s.seen = System.currentTimeMillis();
							shares.put(s.id, s);
						}
					} catch (SocketTimeoutException e) {
						// look for stale ones
					}
					long now = System.currentTimeMillis();
					shares.values().removeIf(s -> now - s.seen > 7000);
					consumer.accept(new ArrayList<>(shares.values()));
				}
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
		});
		return () -> running[0] = false;
	}

	static Share parse(String text, InetAddress from) {
		String[] parts = text.split("\n", -1);
		if (parts.length < 5 || !MAGIC.equals(parts[0])) {
			return null;
		}
		try {
			return new Share(parts[1], parts[2], parts[3], from, Integer
					.parseInt(parts[4].trim()));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	// ------------------------------------------------------------------
	// invitation codes

	/** "FM1-..." with the address the share listens on, and its port. */
	public static String invitationCode(InetAddress address, int port) {
		String raw = address.getHostAddress() + ";" + port;
		return CODE_PREFIX
				+ Base64.getUrlEncoder().withoutPadding().encodeToString(
						raw.getBytes(StandardCharsets.UTF_8));
	}

	/** Addresses and port of a code (also "host:port"), or null. */
	public static List<InetSocketAddress> parseCode(String code) {
		String c = code == null ? "" : code.trim();
		List<InetSocketAddress> result = new ArrayList<>();
		try {
			if (c.toUpperCase().startsWith(CODE_PREFIX)) {
				String raw = new String(Base64.getUrlDecoder().decode(
						c.substring(CODE_PREFIX.length())),
						StandardCharsets.UTF_8);
				String[] parts = raw.split(";");
				int port = Integer.parseInt(parts[1]);
				for (String a : parts[0].split(",")) {
					if (!a.isEmpty()) {
						result.add(new InetSocketAddress(a, port));
					}
				}
			} else if (c.lastIndexOf(':') > 0) {
				int i = c.lastIndexOf(':');
				result.add(new InetSocketAddress(c.substring(0, i), Integer
						.parseInt(c.substring(i + 1))));
			}
		} catch (Exception e) {
			return null;
		}
		return result.isEmpty() ? null : result;
	}

	/** A network of this computer: the interface's name and address. */
	public static final class Network {
		public final String name;
		public final InetAddress address;

		Network(String name, InetAddress address) {
			this.name = name;
			this.address = address;
		}

		public String toString() {
			return name + " (" + address.getHostAddress() + ")";
		}
	}

	/**
	 * The networks a share can listen on; the one the computer uses to
	 * reach other networks (its default route) first.
	 */
	public static List<Network> networks() {
		List<Network> result = new ArrayList<>();
		InetAddress preferred = defaultAddress();
		try {
			Enumeration<NetworkInterface> e = NetworkInterface
					.getNetworkInterfaces();
			for (NetworkInterface ni : e == null ? Collections
					.<NetworkInterface> emptyList() : Collections.list(e)) {
				if (!ni.isUp() || ni.isLoopback()) {
					continue;
				}
				for (InetAddress a : Collections.list(ni.getInetAddresses())) {
					if (a instanceof Inet4Address && !a.isLinkLocalAddress()) {
						Network n = new Network(ni.getDisplayName(), a);
						if (a.equals(preferred)) {
							result.add(0, n);
						} else {
							result.add(n);
						}
					}
				}
			}
		} catch (Exception ex) {
			// none
		}
		return result;
	}

	/**
	 * The local address of the default route. Connecting a UDP socket
	 * sends nothing; it only picks the route. Null when there is none.
	 */
	static InetAddress defaultAddress() {
		try (DatagramSocket s = new DatagramSocket()) {
			s.connect(InetAddress.getByName("192.0.2.1"), 9);
			InetAddress a = s.getLocalAddress();
			return a == null || a.isAnyLocalAddress() ? null : a;
		} catch (Exception e) {
			return null;
		}
	}
}
