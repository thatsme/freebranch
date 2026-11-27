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

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

import freebranch.main.MapTheme;
import freebranch.modes.MindMap;
import freebranch.modes.attributes.MapSettings;

/**
 * Format > Map Theme: the look of the whole map. The theme is a map
 * setting, so choosing one is undoable, saved with the map and shared;
 * formatting set on nodes keeps winning over it.
 */
public class MapThemeMenu extends JMenu implements MenuListener {

	private final MindMapController mController;

	public MapThemeMenu(MindMapController pController) {
		super(pController.getText("map_theme"));
		mController = pController;
		addMenuListener(this);
	}

	public void menuSelected(MenuEvent e) {
		removeAll();
		final MindMap map = mController.getMap();
		MapTheme current = MapTheme.of(map);
		ButtonGroup group = new ButtonGroup();
		for (final MapTheme theme : MapTheme.all()) {
			JRadioButtonMenuItem item = new JRadioButtonMenuItem(
					mController.getText("map_theme_" + theme.getId()));
			item.setSelected(theme == current);
			item.addActionListener(ev -> {
				if (MapTheme.of(map) != theme) {
					MapSettings.set(map, MapTheme.SETTING, theme.getId());
				}
			});
			group.add(item);
			add(item);
		}
	}

	public void menuDeselected(MenuEvent e) {
	}

	public void menuCanceled(MenuEvent e) {
	}
}
