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

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Locale;

import javax.swing.JOptionPane;

import freebranch.extensions.ExportHook;
import freebranch.modes.MindMapNode;
import freebranch.modes.mindmapmode.DocxWriter;
import freebranch.modes.mindmapmode.XlsxWriter;

/**
 * File > Export > As Word document (.docx) / As Excel workbook (.xlsx). The
 * plugin property "format" is docx or xlsx.
 */
public class ExportToOffice extends ExportHook {

	public void startupMapHook() {
		super.startupMapHook();
		String format = getResourceString("format");
		MindMapNode root = getController().getMap().getRootNode();
		File file = chooseFile(format, getResourceString("file_description"),
				null);
		if (file == null) {
			return;
		}
		try (OutputStream out = new BufferedOutputStream(new FileOutputStream(
				file))) {
			if ("xlsx".equals(format)) {
				XlsxWriter.write(root, out);
			} else {
				DocxWriter.write(root, out, Locale.getDefault());
			}
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
			JOptionPane.showMessageDialog(getController().getFrame()
					.getContentPane(), e.getLocalizedMessage(), "FreeBranch",
					JOptionPane.ERROR_MESSAGE);
		}
	}
}
