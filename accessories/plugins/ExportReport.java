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

package accessories.plugins;

import java.io.File;
import java.text.MessageFormat;

import javax.swing.JOptionPane;

import accessories.plugins.util.xslt.StylesheetExportDialog;
import accessories.plugins.util.xslt.XmlExporter;
import freebranch.extensions.ExportHook;
import freebranch.main.Tools;
import freebranch.modes.MindMap;
import freebranch.modes.mindmapmode.actions.ExportReportAction;

/**
 * Exports the map with its report stylesheet (root property Report): asks
 * where to save, transforms like File > Export > Using XSLT and opens an
 * HTML result. Started from File > Export > "Report: name".
 */
public class ExportReport extends ExportHook {

	public void startupMapHook() {
		super.startupMapHook();
		MindMap map = getController().getMap();
		String report = ExportReportAction.reportOf(map);
		if (report == null) {
			return;
		}
		StylesheetExportDialog.Entry entry = StylesheetExportDialog.resolve(
				report, map.getFile(), getController().getFrame());
		if (entry == null) {
			JOptionPane.showMessageDialog(getController().getFrame()
					.getContentPane(), MessageFormat.format(getController()
					.getText("export_report_missing"), report), "FreeBranch",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		String extension = StylesheetExportDialog.extension(entry);
		File target = chooseFile(extension, extension.toUpperCase(), null);
		if (target == null) {
			return;
		}
		String error = new XmlExporter().transform(map, entry.url, target);
		if (error != null) {
			JOptionPane.showMessageDialog(getController().getFrame()
					.getContentPane(), error, "FreeBranch",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		if (XmlExporter.isHtml(target)) {
			try {
				getController().getFrame().openDocument(Tools.fileToUrl(target));
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
		}
	}
}
