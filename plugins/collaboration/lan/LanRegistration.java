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
import java.util.Collections;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

import freebranch.extensions.HookRegistration;
import freebranch.modes.MindMap;
import freebranch.modes.ModeController;
import freebranch.modes.mindmapmode.MindMapController;

/**
 * Plugin registration. For automatic tests, system properties start a
 * session without dialogs: freebranch.lan.share=password (share the first
 * map) and freebranch.lan.join=password (join the first share found, or the
 * address in freebranch.lan.address, e.g. 127.0.0.1:47701). For an encrypted
 * map, freebranch.lan.mappassword is its password (the host unlocks the map
 * with it first).
 */
public class LanRegistration implements HookRegistration {

	private static boolean sAutoStarted;
	private final ModeController mController;

	public LanRegistration(ModeController controller, MindMap map) {
		mController = controller;
	}

	public void register() {
		synchronized (LanRegistration.class) {
			if (sAutoStarted) {
				return;
			}
			if (System.getProperty("freebranch.lan.share") == null
					&& System.getProperty("freebranch.lan.join") == null) {
				return;
			}
			sAutoStarted = true;
		}
		Timer t = new Timer(3000, e -> autoStart());
		t.setRepeats(false);
		t.start();
	}

	/**
	 * Tests: freebranch.lan.edit=text adds a child with that text to the root
	 * of the shared map, a few seconds after the session started (the same
	 * path as an edit by hand).
	 */
	private void autoEdit() {
		final String text = System.getProperty("freebranch.lan.edit");
		if (text == null) {
			return;
		}
		Timer t = new Timer(10000, e -> {
			MindMapController mc = (MindMapController) mController
					.getController().getModeController();
			freebranch.modes.MindMapNode root = mc.getMap().getRootNode();
			freebranch.modes.MindMapNode child = mc.addNewNode(root, root
					.getChildCount(), false);
			mc.setNodeText(child, text);
		});
		t.setRepeats(false);
		t.start();
	}

	private void autoStart() {
		autoEdit();
		MindMapController mc = (MindMapController) mController.getController()
				.getModeController();
		String share = System.getProperty("freebranch.lan.share");
		if (share != null) {
			try {
				if (mapPassword() != null) {
					freebranch.modes.mindmapmode.EncryptedNodes.unlockAll(mc, mc
							.getMap().getRootNode(), new StringBuffer()
							.append(mapPassword()));
				}
				// freebranch.lan.bind (tests: 127.0.0.1) replaces the network;
				// without it the first network, announced there
				boolean fixed = System.getProperty("freebranch.lan.bind") != null;
				java.util.List<LanDiscovery.Network> networks = LanDiscovery
						.networks();
				java.net.InetAddress address = fixed || networks.isEmpty() ? java.net.InetAddress
						.getLoopbackAddress()
						: networks.get(0).address;
				new LanHost(mc, "Host", share.toCharArray(), mapPassword(),
						LanCollaboration.mapTitle(mc), address, !fixed);
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
			return;
		}
		final String password = System.getProperty("freebranch.lan.join");
		String address = System.getProperty("freebranch.lan.address");
		if (address != null) {
			Thread.ofVirtual().start(() -> {
				try {
					LanGuest.join(mc.getController(), LanDiscovery
							.parseCode(address), "Guest", password
							.toCharArray(), title -> mapPassword());
				} catch (Exception e) {
					freebranch.main.Resources.getInstance().logException(e);
				}
			});
			return;
		}
		final Runnable[] stop = new Runnable[1];
		final boolean[] done = { false };
		stop[0] = LanDiscovery.listen(found -> {
			synchronized (done) {
				if (done[0] || found.isEmpty()) {
					return;
				}
				done[0] = true;
			}
			stop[0].run();
			LanDiscovery.Share s = found.get(0);
			try {
				LanGuest.join(mc.getController(), Collections
						.singletonList(new InetSocketAddress(s.address, s.port)),
						"Guest", password.toCharArray(), title -> mapPassword());
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
		});
	}

	/** Tests: the password of an encrypted map, or null. */
	private static char[] mapPassword() {
		String pw = System.getProperty("freebranch.lan.mappassword");
		return pw == null ? null : pw.toCharArray();
	}

	public void deRegister() {
	}

	static void later(Runnable r) {
		SwingUtilities.invokeLater(r);
	}
}
