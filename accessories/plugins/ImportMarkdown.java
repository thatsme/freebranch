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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;

import freebranch.controller.Controller;
import freebranch.extensions.ExportHook;
import freebranch.extensions.ModeControllerHookAdapter;
import freebranch.main.FreeBranchCommon;
import freebranch.main.FreeBranchMain;

import freebranch.modes.FreeBranchFileDialog;
import freebranch.modes.MindMap;
import freebranch.modes.ModeController;
import freebranch.modes.mindmapmode.MarkdownConverter;
import freebranch.modes.mindmapmode.MindMapMapModel;

/**
 * File > Import > Markdown: opens a Markdown file as a new, unsaved map
 * (headings and lists become branches, paragraphs notes).
 */
public class ImportMarkdown extends ModeControllerHookAdapter {

	public void startupMapHook() {
		super.startupMapHook();
		ModeController controller = getController();
		FreeBranchFileDialog chooser = controller
				.getFileChooser(new ExportHook.ImageFilter("md",
						getResourceString("file_description")));
		if (chooser.showOpenDialog(controller.getFrame().getContentPane()) != JFileChooser.APPROVE_OPTION) {
			return;
		}
		File markdown = chooser.getSelectedFile();
		try {
			String text = new String(Files.readAllBytes(markdown.toPath()),
					StandardCharsets.UTF_8);
			String title = markdown.getName().replaceFirst("\\.[^.]*$", "");
			importMap(controller.getFrame(), controller, text, title);
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
			JOptionPane.showMessageDialog(controller.getFrame()
					.getContentPane(), e.getLocalizedMessage(), "FreeBranch",
					JOptionPane.ERROR_MESSAGE);
		}
	}

	/** Opens the Markdown as a new map that has not been saved yet. */
	static void importMap(FreeBranchMain frame, ModeController controller,
			String markdown, String title) throws Exception {
		File temp = File.createTempFile("import-", "."
				+ FreeBranchCommon.FREEBRANCH_FILE_EXTENSION_WITHOUT_DOT,
				new File(frame.getFreeBranchDirectory()));
		try {
			try (Writer out = new OutputStreamWriter(
					new FileOutputStream(temp), "UTF-8")) {
				out.write(MarkdownConverter.toMapXml(markdown, title));
			}
			ModeController loaded = controller.load(temp);
			MindMap map = loaded.getMap();
			String tempEntry = map.getRestorable();
			if (map instanceof MindMapMapModel) {
				// not the temporary file: Save asks where to put the map
				((MindMapMapModel) map).restoreFromBackup(null);
			}
			Controller main = frame.getController();
			main.getMapModuleManager().updateMapModuleName();
			main.getLastOpenedList().remove(tempEntry);
		} finally {
			temp.delete();
		}
	}
}
