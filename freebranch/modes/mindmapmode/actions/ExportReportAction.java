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

package freebranch.modes.mindmapmode.actions;

import java.awt.event.ActionEvent;
import java.text.MessageFormat;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JMenuItem;

import freebranch.controller.MenuItemEnabledListener;
import freebranch.modes.MindMap;
import freebranch.modes.attributes.MapSettings;
import freebranch.modes.mindmapmode.MindMapController;

/**
 * File > Export > "Report: name": only shown for a map with the map
 * setting "report" (the name of a stylesheet). The export itself is the
 * plugin accessories/plugins/ExportReport.
 */
public class ExportReportAction extends AbstractAction implements
		MenuItemEnabledListener {

	public static final String HOOK = "accessories/plugins/ExportReport.properties";

	private final MindMapController mController;

	public ExportReportAction(MindMapController controller) {
		super(controller.getText("export_report_menu"));
		mController = controller;
	}

	/** The map's report stylesheet name (map setting "report"), or null. */
	public static String reportOf(MindMap map) {
		return MapSettings.get(map, MapSettings.REPORT);
	}

	public boolean isEnabled(JMenuItem pItem, Action pAction) {
		String report = reportOf(mController.getMap());
		pItem.setVisible(report != null);
		if (report != null) {
			String name = new java.io.File(report).getName().replaceFirst(
					"\\.xslt?$", "");
			pItem.setText(MessageFormat.format(
					mController.getText("export_report"), name));
		}
		return report != null;
	}

	public void actionPerformed(ActionEvent e) {
		if (reportOf(mController.getMap()) != null) {
			mController.createModeControllerHook(HOOK);
		}
	}
}
