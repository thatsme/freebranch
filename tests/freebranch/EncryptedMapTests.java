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

import java.awt.Rectangle;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import javax.swing.JPanel;

import freebranch.main.FreeBranch;
import freebranch.main.Tools;
import freebranch.modes.MindMapNode;
import freebranch.modes.mindmapmode.EncryptedMindMapNode;
import freebranch.modes.mindmapmode.EncryptedNodes;
import freebranch.modes.mindmapmode.MindMapMapModel;
import freebranch.view.mindmapview.IndependantMapViewCreator;
import freebranch.view.mindmapview.MapView;

/** A map with an encrypted node from FreeMind 1.0, opened and saved again. */
public class EncryptedMapTests extends FreeBranchTestBase {

	private static final String HIDDEN = "hidden child 4711";

	public void testOldEncryptedNodeOpensAndIsSavedWithAes() throws Exception {
		File dir = new File("bin/test-encrypted-map");
		dir.mkdirs();
		File map = new File(dir, "secret.mm");
		File saved = new File(dir, "secret-saved.mm");

		// the encrypted part: a small map whose root holds the hidden children
		String inner = MindMapMapModel.MAP_INITIAL_START + "1.0.1\">"
				+ "<node TEXT=\"Vault\"><node TEXT=\"" + HIDDEN + "\"/></node></map>";
		String des = new Tools.SingleDesEncrypter(new StringBuffer("s3cret"))
				.encrypt(inner);
		write(map, "<map version=\"1.0.1\"><node TEXT=\"Root\">"
				+ "<node TEXT=\"Vault\" ENCRYPTED_CONTENT=\"" + des
				+ "\"/></node></map>");

		MapView view = open(map);
		EncryptedMindMapNode vault = (EncryptedMindMapNode) child(view
				.getModel().getRootNode(), 0);
		assertFalse("wrong password must fail", vault.decrypt(new StringBuffer(
				"nope")));
		assertTrue(vault.decrypt(new StringBuffer("s3cret")));
		assertEquals(HIDDEN, child(vault, 0).getPlainTextContent());

		assertTrue(((MindMapMapModel) view.getModel()).save(saved));
		String xml = new String(Files.readAllBytes(saved.toPath()),
				StandardCharsets.UTF_8);
		assertTrue(xml, xml.indexOf("ENCRYPTED_CONTENT=\"AES1:") >= 0);
		assertTrue("hidden text stored in clear", xml.indexOf(HIDDEN) < 0);

		// and the new format opens again
		MapView again = open(saved);
		EncryptedMindMapNode vault2 = (EncryptedMindMapNode) child(again
				.getModel().getRootNode(), 0);
		assertTrue(vault2.decrypt(new StringBuffer("s3cret")));
		assertEquals(HIDDEN, child(vault2, 0).getPlainTextContent());
	}

	/**
	 * A shared encrypted map: the host sends it as it saves it (locked), the
	 * guest unlocks every encrypted node with the map password, and both
	 * copies name their nodes alike (the node ids survive).
	 */
	public void testEncryptedMapUnlocksWholeAndKeepsNodeIds() throws Exception {
		File dir = new File("bin/test-encrypted-map");
		dir.mkdirs();
		File map = new File(dir, "whole.mm");
		File sent = new File(dir, "whole-sent.mm");
		StringBuffer pw = new StringBuffer("m4p-secret");

		// inside the nested encrypted node
		String nested = MindMapMapModel.MAP_INITIAL_START + "1.0.1\">"
				+ "<node TEXT=\"Nested\"><node ID=\"ID_deep\" TEXT=\"" + HIDDEN
				+ "\"/></node></map>";
		// inside the encrypted root: a plain child and the nested node
		String inner = MindMapMapModel.MAP_INITIAL_START + "1.0.1\">"
				+ "<node TEXT=\"Root\"><node ID=\"ID_plain\" TEXT=\"Plain\"/>"
				+ "<node ID=\"ID_nested\" TEXT=\"Nested\" ENCRYPTED_CONTENT=\""
				+ new freebranch.main.MapEncryption(pw).encrypt(nested)
				+ "\"/></node></map>";
		write(map, "<map version=\"1.0.1\"><node TEXT=\"Root\" ENCRYPTED_CONTENT=\""
				+ new freebranch.main.MapEncryption(pw).encrypt(inner)
				+ "\"/></map>");

		MapView view = open(map);
		MindMapNode root = view.getModel().getRootNode();
		assertTrue(root instanceof EncryptedMindMapNode);
		assertTrue(EncryptedNodes.anyLocked(root));
		assertFalse("wrong password must fail", EncryptedNodes.unlockAll(null,
				root, new StringBuffer("nope")));
		assertTrue(EncryptedNodes.anyLocked(root));
		assertTrue(EncryptedNodes.unlockAll(null, root, pw));
		assertFalse("nested nodes are unlocked too", EncryptedNodes
				.anyLocked(root));
		assertEquals(2, EncryptedNodes.find(root).size());
		assertTrue(EncryptedNodes.allAccept(root, pw));
		assertFalse(EncryptedNodes.allAccept(root, new StringBuffer("nope")));
		assertEquals(HIDDEN, view.getModel().getLinkRegistry().getTargetForId(
				"ID_deep").getPlainTextContent());

		// what the host sends: the map as saved, encrypted
		java.io.StringWriter xml = new java.io.StringWriter();
		((MindMapMapModel) view.getModel()).getXml(xml);
		assertTrue("hidden text sent in clear", xml.toString().indexOf(HIDDEN) < 0);
		write(sent, xml.toString());

		// the guest's copy
		MapView guest = open(sent);
		MindMapNode guestRoot = guest.getModel().getRootNode();
		assertTrue(EncryptedNodes.anyLocked(guestRoot));
		assertTrue(EncryptedNodes.unlockAll(null, guestRoot, pw));
		for (String id : new String[] { "ID_plain", "ID_nested", "ID_deep" }) {
			assertNotNull("node id " + id + " on the guest", guest.getModel()
					.getLinkRegistry().getTargetForId(id));
		}
		assertEquals(HIDDEN, guest.getModel().getLinkRegistry()
				.getTargetForId("ID_deep").getPlainTextContent());
	}

	public void testSharedFlag() throws Exception {
		File dir = new File("bin/test-encrypted-map");
		dir.mkdirs();
		File map = new File(dir, "plain.mm");
		write(map, "<map version=\"1.0.1\"><node TEXT=\"Root\"/></map>");
		freebranch.modes.MindMap m = open(map).getModel();
		assertFalse(EncryptedNodes.isShared(m));
		EncryptedNodes.setShared(m, true);
		assertTrue(EncryptedNodes.isShared(m));
		EncryptedNodes.setShared(m, false);
		assertFalse(EncryptedNodes.isShared(m));
		assertTrue(EncryptedNodes.find(m.getRootNode()).isEmpty());
	}

	private MapView open(File file) throws Exception {
		mFreeBranchMain.getProperties().setProperty(
				FreeBranch.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		return new IndependantMapViewCreator().createMapViewForFile(
				file.getPath(), parent, mFreeBranchMain);
	}

	private static MindMapNode child(MindMapNode node, int i) {
		return (MindMapNode) node.getChildAt(i);
	}

	private static void write(File f, String s) throws Exception {
		try (Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8")) {
			w.write(s);
		}
	}
}
