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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import freebranch.controller.Controller;
import freebranch.extensions.ExportHook;
import freebranch.extensions.ModeControllerHookAdapter;
import freebranch.main.FreeBranchCommon;
import freebranch.modes.FreeBranchFileDialog;
import freebranch.modes.MindMap;
import freebranch.modes.ModeController;
import freebranch.modes.mindmapmode.MindMapMapModel;

/**
 * File > Import > OPML: opens an outline (from XMind, OmniOutliner,
 * Workflowy and other outliners) as a new, unsaved map. Notes (_note) and
 * other outline attributes (as properties) are kept.
 */
public class ImportOpml extends ModeControllerHookAdapter {

	public void startupMapHook() {
		super.startupMapHook();
		ModeController controller = getController();
		FreeBranchFileDialog chooser = controller
				.getFileChooser(new ExportHook.ImageFilter("opml",
						getResourceString("file_description")));
		if (chooser.showOpenDialog(controller.getFrame().getContentPane()) != JFileChooser.APPROVE_OPTION) {
			return;
		}
		File opml = chooser.getSelectedFile();
		try {
			URL xsl = getResource("accessories/opml2mm.xsl");
			byte[] map = toMap(opml, xsl);
			File temp = File.createTempFile("import-", "."
					+ FreeBranchCommon.FREEBRANCH_FILE_EXTENSION_WITHOUT_DOT,
					new File(controller.getFrame().getFreeBranchDirectory()));
			try {
				try (FileOutputStream out = new FileOutputStream(temp)) {
					out.write(map);
				}
				ModeController loaded = controller.load(temp);
				MindMap loadedMap = loaded.getMap();
				String tempEntry = loadedMap.getRestorable();
				if (loadedMap instanceof MindMapMapModel) {
					// not the temporary file: Save asks where to put the map
					((MindMapMapModel) loadedMap).restoreFromBackup(null);
				}
				Controller main = controller.getFrame().getController();
				main.getMapModuleManager().updateMapModuleName();
				main.getLastOpenedList().remove(tempEntry);
			} finally {
				temp.delete();
			}
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
			JOptionPane.showMessageDialog(controller.getFrame()
					.getContentPane(), e.getLocalizedMessage(), "FreeBranch",
					JOptionPane.ERROR_MESSAGE);
		}
	}

	/** The OPML file as FreeBranch map XML. */
	public static byte[] toMap(File opml, URL opml2mm) throws Exception {
		try (InputStream xsl = opml2mm.openStream()) {
			Transformer t = freebranch.main.XmlSecurity.transformerFactory().newTransformer(
					new StreamSource(xsl));
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			// OPML of other programs may carry a DOCTYPE: accepted, never loaded
			t.transform(freebranch.main.XmlSecurity.input(new StreamSource(opml),
					true), new StreamResult(out));
			return out.toByteArray();
		}
	}
}
