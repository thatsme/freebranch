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
package freebranch.modes.mindmapmode;

import java.io.File;
import java.net.MalformedURLException;
import java.util.Iterator;
import java.util.List;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

import freebranch.main.Tools;
import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.view.MapModule;

/**
 * Insert > Link to Map: the other open maps; choosing one links the
 * selected nodes to it (clicking the link opens the map). The list is made
 * when the menu opens, so it shows the maps open at that moment. The link
 * is relative to the map when the preferences say so (the default), like a
 * link chosen with Hyperlink (File Chooser), and undone in one step.
 */
public class LinkToMapMenu extends JMenu implements MenuListener {

	private final MindMapController mController;

	public LinkToMapMenu(MindMapController pController) {
		super(pController.getText("link_to_map"));
		mController = pController;
		addMenuListener(this);
	}

	public void menuSelected(MenuEvent e) {
		removeAll();
		MindMap current = mController.getMap();
		List maps = mController.getController().getMapModuleManager()
				.getMapModuleVector();
		for (Iterator it = maps.iterator(); it.hasNext();) {
			MapModule module = (MapModule) it.next();
			MindMap map = module.getModel();
			if (map == current) {
				continue;
			}
			final File file = map.getFile();
			JMenuItem item = new JMenuItem(module.getDisplayName());
			if (file == null) {
				// a new map: there is no file to link to yet
				item.setEnabled(false);
				item.setToolTipText(mController.getText("link_to_map_unsaved"));
			} else {
				item.setToolTipText(file.getPath());
				item.addActionListener(ev -> linkSelectedNodesTo(file));
			}
			add(item);
		}
		if (getMenuComponentCount() == 0) {
			JMenuItem none = new JMenuItem(mController.getText("link_to_map_none"));
			none.setEnabled(false);
			add(none);
		}
	}

	public void menuDeselected(MenuEvent e) {
	}

	public void menuCanceled(MenuEvent e) {
	}

	/** Links the selected nodes to the map saved as pMapFile. */
	void linkSelectedNodesTo(File pMapFile) {
		String link = linkTo(pMapFile, mController.getMap().getFile());
		for (Iterator it = mController.getSelecteds().iterator(); it.hasNext();) {
			mController.setLink((MindMapNode) it.next(), link);
		}
	}

	/**
	 * The link to pTarget from a map saved as pFrom (null: not saved, the
	 * link is absolute).
	 */
	static String linkTo(File pTarget, File pFrom) {
		if (pFrom != null) {
			return Tools.fileToRelativeUrlString(pTarget, pFrom);
		}
		try {
			return Tools.fileToUrl(pTarget).toString();
		} catch (MalformedURLException e) {
			return pTarget.getAbsolutePath();
		}
	}
}
