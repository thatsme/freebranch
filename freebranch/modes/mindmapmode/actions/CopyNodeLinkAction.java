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
package freebranch.modes.mindmapmode.actions;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import freebranch.main.Tools;
import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.mindmapmode.MindMapController;

/**
 * Edit > Copy Link to Node: puts a link to the selected node on the
 * clipboard, "file:/path/map.mm#ID_123" for a saved map, "#ID_123" for a new
 * one. Set as a hyperlink of a node (Hyperlink (Text Field)), it opens the
 * map and centers the node; in the same map it is stored as "#ID_123", in
 * another map relative to that map.
 */
public class CopyNodeLinkAction extends FreemindAction {

	private final MindMapController mController;

	public CopyNodeLinkAction(MindMapController pController) {
		super("copy_node_link", (String) null, pController);
		mController = pController;
	}

	public void actionPerformed(ActionEvent e) {
		MindMapNode node = mController.getSelected();
		if (node == null) {
			return;
		}
		MindMap map = mController.getMap();
		String id = ensureSavedId(map, node);
		String link = linkTo(map.getFile(), id);
		Toolkit.getDefaultToolkit().getSystemClipboard()
				.setContents(new StringSelection(link), null);
		mController.getFrame().out(
				Tools.expandPlaceholders(mController.getText("copy_node_link_done"),
						link));
	}

	/**
	 * The node's ID, created when it has none. An ID is often only known in
	 * memory (selecting or editing a node creates one), and the link works
	 * only once it is in the file: when the saved file does not contain it,
	 * the map is marked as changed so that it is saved with the next save
	 * or on closing. Registering it as a link target keeps it in the file
	 * with every save option.
	 */
	private String ensureSavedId(MindMap pMap, MindMapNode pNode) {
		String id = pNode.getObjectId(mController);
		pMap.getLinkRegistry().registerLocalHyperlinkId(id);
		if (pMap.isSaved() && !isInFile(pMap.getFile(), id)) {
			pMap.setSaved(false);
		}
		return id;
	}

	/** True when the saved map pFile has a node with the ID pId. */
	static boolean isInFile(File pFile, String pId) {
		if (pFile == null || !pFile.isFile()) {
			return false;
		}
		try {
			String text = new String(Files.readAllBytes(pFile.toPath()),
					StandardCharsets.ISO_8859_1);
			return text.contains("ID=\"" + pId + "\"");
		} catch (IOException ex) {
			return false;
		}
	}

	/** The link to node pId of the map saved as pMapFile (null: not saved). */
	public static String linkTo(File pMapFile, String pId) {
		if (pMapFile == null) {
			return "#" + pId;
		}
		try {
			return Tools.fileToUrl(pMapFile) + "#" + pId;
		} catch (MalformedURLException ex) {
			freebranch.main.Resources.getInstance().logException(ex);
			return "#" + pId;
		}
	}
}
