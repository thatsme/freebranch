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

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import freebranch.controller.Controller;
import freebranch.main.FreeBranchMain;
import freebranch.modes.MindMap;
import freebranch.modes.ModeController;
import freebranch.view.mindmapview.MapView;

/**
 * Map templates: File > New from Template makes a new, untitled map from
 * one, File > Save as Template adds the current map to "My templates".
 *
 * A template is a map file "Name.mm" with an optional preview "Name.png"
 * and description "Name.txt" next to it. The program's templates are in
 * doc/templates, the user's in the templates folder of the user directory
 * (~/.freebranch/templates).
 */
public final class Templates {

	/** The built-in template that is listed first. */
	private static final String BLANK = "blank";

	/** Width and height of the previews written for new templates. */
	private static final int PREVIEW_WIDTH = 640;
	private static final int PREVIEW_HEIGHT = 290;

	/** One template. */
	public static final class Template {
		public final File map;
		public final String title;
		public final String description;
		/** the preview picture, or null */
		public final File preview;
		public final boolean builtIn;

		Template(File pMap, boolean pBuiltIn) {
			map = pMap;
			builtIn = pBuiltIn;
			String base = baseName(pMap);
			title = pBuiltIn ? Controller.exampleTitle(pMap) : base;
			File png = new File(pMap.getParentFile(), base + ".png");
			preview = png.isFile() ? png : null;
			description = read(new File(pMap.getParentFile(), base + ".txt"));
		}
	}

	private Templates() {
	}

	public static File builtInFolder(FreeBranchMain pFrame) {
		return new File(pFrame.getFreeBranchBaseDir(), "doc" + File.separator
				+ "templates");
	}

	public static File userFolder(FreeBranchMain pFrame) {
		return new File(pFrame.getFreeBranchDirectory(), "templates");
	}

	/** The program's templates: "Blank" first, the others by title. */
	public static List<Template> builtIn(FreeBranchMain pFrame) {
		List<Template> result = list(builtInFolder(pFrame), true);
		result.sort(Comparator.comparing((Template t) -> !BLANK
				.equals(baseName(t.map))).thenComparing(t -> t.title
				.toLowerCase()));
		return result;
	}

	/** The user's templates, by title. */
	public static List<Template> user(FreeBranchMain pFrame) {
		List<Template> result = list(userFolder(pFrame), false);
		result.sort(Comparator.comparing(t -> t.title.toLowerCase()));
		return result;
	}

	public static List<Template> list(File pFolder, boolean pBuiltIn) {
		File[] maps = pFolder.listFiles((dir, name) -> name.toLowerCase()
				.endsWith(".mm"));
		List<Template> result = new ArrayList<>();
		for (File map : maps == null ? new File[0] : maps) {
			result.add(new Template(map, pBuiltIn));
		}
		return result;
	}

	/**
	 * Opens a new, untitled map with the template's content. The template is
	 * read from a temporary copy, so that it is never locked or changed.
	 */
	public static void open(MindMapController pController, Template pTemplate)
			throws Exception {
		File copy = File.createTempFile("freebranch-template", ".mm");
		try {
			Files.copy(pTemplate.map.toPath(), copy.toPath(),
					StandardCopyOption.REPLACE_EXISTING);
			Controller controller = pController.getController();
			ModeController loaded = pController.load(copy);
			MindMap map = loaded.getMap();
			String entry = map.getRestorable();
			if (map instanceof MindMapMapModel) {
				((MindMapMapModel) map).becomeUntitled();
			}
			controller.getMapModuleManager().updateMapModuleName();
			controller.getLastOpenedList().remove(entry);
			loaded.getView().moveToRoot();
		} finally {
			copy.delete();
		}
	}

	/** The file a user template with this name is saved as. */
	public static File fileFor(FreeBranchMain pFrame, String pName) {
		return new File(userFolder(pFrame), safeName(pName) + ".mm");
	}

	/**
	 * Saves the map of pController as the user template pName, with a
	 * preview of its view and the description (may be empty).
	 */
	public static File save(MindMapController pController, String pName,
			String pDescription) throws IOException {
		File file = fileFor(pController.getFrame(), pName);
		File folder = file.getParentFile();
		if (!folder.isDirectory() && !folder.mkdirs()) {
			throw new IOException("Cannot create " + folder);
		}
		try (Writer out = new BufferedWriter(new OutputStreamWriter(
				new FileOutputStream(file)))) {
			((MindMapMapModel) pController.getMap()).getXml(out);
		}
		String base = baseName(file);
		File description = new File(folder, base + ".txt");
		if (pDescription != null && !pDescription.trim().isEmpty()) {
			Files.write(description.toPath(), pDescription.trim().getBytes(
					StandardCharsets.UTF_8));
		} else {
			description.delete();
		}
		writePreview(pController.getView(), new File(folder, base + ".png"));
		return file;
	}

	/** Deletes a user template with its preview and description. */
	public static void delete(Template pTemplate) {
		if (pTemplate.builtIn) {
			return;
		}
		String base = baseName(pTemplate.map);
		File folder = pTemplate.map.getParentFile();
		pTemplate.map.delete();
		new File(folder, base + ".png").delete();
		new File(folder, base + ".txt").delete();
	}

	/**
	 * A picture of the middle of the map: the part around the root in the
	 * proportions of the preview (a wide map is cut at the sides), drawn at
	 * the preview's size so that it stays sharp.
	 */
	static void writePreview(MapView pView, File pFile) throws IOException {
		Rectangle map = pView.getInnerBounds();
		if (map.width <= 0 || map.height <= 0) {
			return;
		}
		int margin = 16;
		map.grow(margin, margin);
		double aspect = (double) PREVIEW_WIDTH / PREVIEW_HEIGHT;
		java.awt.Component root = pView.getRoot().getMainView();
		java.awt.Point center = SwingUtilities.convertPoint(root, root
				.getWidth() / 2, root.getHeight() / 2, pView);
		// at least 70% of a wide map, the whole height of a tall one
		double width;
		double height;
		if ((double) map.width / map.height > aspect) {
			width = Math.max(map.height * aspect, map.width * 0.7d);
			height = width / aspect;
		} else {
			height = map.height;
			width = height * aspect;
		}
		// centered on the root, but inside the map where it is larger
		double x = width >= map.width ? map.getCenterX() - width / 2 : Math
				.max(map.x, Math.min(center.x - width / 2, map.x + map.width
						- width));
		double y = height >= map.height ? map.getCenterY() - height / 2
				: Math.max(map.y, Math.min(center.y - height / 2, map.y
						+ map.height - height));
		double scale = PREVIEW_WIDTH / width;
		BufferedImage preview = new BufferedImage(PREVIEW_WIDTH,
				PREVIEW_HEIGHT, BufferedImage.TYPE_INT_RGB);
		Graphics2D g = preview.createGraphics();
		g.setColor(pView.getBackground());
		g.fillRect(0, 0, PREVIEW_WIDTH, PREVIEW_HEIGHT);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
				RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.scale(scale, scale);
		g.translate(-x, -y);
		pView.paint(g);
		g.dispose();
		ImageIO.write(preview, "png", pFile);
	}

	/** A name usable as file name on all systems. */
	public static String safeName(String pName) {
		String name = pName == null ? "" : pName.trim()
				.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "-");
		return name.isEmpty() ? "Template" : name;
	}

	static String baseName(File pFile) {
		return pFile.getName().replaceFirst("(?i)\\.mm$", "");
	}

	private static String read(File pFile) {
		try {
			return pFile.isFile() ? new String(Files.readAllBytes(pFile
					.toPath()), StandardCharsets.UTF_8).trim() : "";
		} catch (IOException e) {
			return "";
		}
	}
}
