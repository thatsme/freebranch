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
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;

import javax.swing.JOptionPane;

import freebranch.extensions.ExportHook;
import freebranch.modes.MindMapNode;
import freebranch.modes.mindmapmode.MarkdownConverter;

/** File > Export > Markdown: the whole map, or the selected branch. */
public class ExportToMarkdown extends ExportHook {

	public void startupMapHook() {
		super.startupMapHook();
		boolean branchOnly = "branch".equals(getResourceString("scope"));
		MindMapNode start = branchOnly ? getController().getSelected()
				: getController().getMap().getRootNode();
		if (start == null) {
			return;
		}
		File file = chooseFile("md", getResourceString("file_description"),
				null);
		if (file == null) {
			return;
		}
		try (Writer out = new OutputStreamWriter(new FileOutputStream(file),
				"UTF-8")) {
			out.write(MarkdownConverter.toMarkdown(start));
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
			JOptionPane.showMessageDialog(getController().getFrame()
					.getContentPane(), e.getLocalizedMessage(), "FreeBranch",
					JOptionPane.ERROR_MESSAGE);
		}
	}
}
