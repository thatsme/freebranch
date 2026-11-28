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

package plugins.collaboration.lan;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;

import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;

import freebranch.controller.Controller;
import freebranch.controller.MapModuleManager;
import freebranch.controller.MapModuleManager.MapModuleChangeObserver;
import freebranch.controller.MapModuleManager.MapTitleContributor;
import freebranch.modes.MindIcon;
import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.Mode;
import freebranch.modes.ModeController;
import freebranch.modes.attributes.NodeAttributeTableModel;
import freebranch.modes.mindmapmode.EncryptedNodes;
import freebranch.modes.mindmapmode.MindMapController;
import freebranch.modes.mindmapmode.MindMapMapModel;
import freebranch.modes.mindmapmode.actions.xml.ActionFilter;
import freebranch.modes.mindmapmode.actions.xml.ActionPair;
import freebranch.view.MapModule;
import freebranch.view.mindmapview.NodeView;

/**
 * A shared map: the host's or a guest's side. Catches every local edit (an
 * action filter that sees the final do/undo pair), applies remote edits
 * without sending them again, shows who is where (a colored dot next to
 * each participant's selected node) and adds "shared (n)" to the tab title.
 * Everything touching the map runs on the Swing thread.
 */
public abstract class LanSession implements ActionFilter.FinalActionFilter,
		MapTitleContributor, MapModuleChangeObserver {

	/** Colors given to participants in turn. */
	static final Color[] COLORS = { new Color(0x2563eb), new Color(0xdc2626),
			new Color(0x16a34a), new Color(0xd97706), new Color(0x9333ea),
			new Color(0x0891b2), new Color(0xdb2777), new Color(0x65a30d) };

	/** A participant as everyone sees them. */
	static final class Person {
		/** The participant's FreeBranch instance id. */
		final String id;
		final String name;
		final int color;
		final boolean host;

		Person(String id, String name, int color, boolean host) {
			this.id = id;
			this.name = name;
			this.color = color;
			this.host = host;
		}
	}

	private static final Map<MindMap, LanSession> SESSIONS = new HashMap<>();

	protected MindMapController mController;
	protected MindMap mMap;
	protected final Controller mMain;
	protected final String mMyId;
	protected final String mMyName;
	/** True while a remote edit is applied (not sent again). */
	private boolean mApplying;
	/** True while the map is replaced (closing the old one is no leave). */
	protected boolean mReplacing;
	protected final Map<String, Person> mPeople = new LinkedHashMap<>();
	/** Selected node id of each other participant. */
	private final Map<String, String> mPresence = new HashMap<>();
	private boolean mEnded;

	private final ModeController.NodeSelectionListener mSelection = new ModeController.NodeSelectionListener() {
		public void onUpdateNodeHook(MindMapNode node) {
		}

		public void onFocusNode(NodeView node) {
			if (node != null) {
				selected(idOf(node.getModel()));
			}
		}

		public void onLostFocusNode(NodeView node) {
		}

		public void onSaveNode(MindMapNode node) {
		}

		public void onSelectionChange(NodeView node, boolean selected) {
		}
	};

	protected LanSession(Controller main, String myId, String myName) {
		mMain = main;
		mMyId = myId;
		mMyName = myName;
	}

	/** The session of a map, or null. */
	public static synchronized LanSession of(MindMap map) {
		return SESSIONS.get(map);
	}

	// ------------------------------------------------------------------
	// binding to a map (EDT)

	protected void bind(MindMapController controller) {
		mController = controller;
		mMap = controller.getMap();
		synchronized (LanSession.class) {
			SESSIONS.put(mMap, this);
		}
		EncryptedNodes.setShared(mMap, true);
		giveEveryNodeAnId();
		controller.getActionFactory().registerFilter(this);
		controller.registerNodeSelectionListener(mSelection, false);
		mMain.registerMapTitleContributor(this);
		mMain.getMapModuleManager().addListener(this);
		updateTitle();
	}

	protected void unbind() {
		if (mController == null) {
			return;
		}
		clearPresence();
		mController.getActionFactory().deregisterFilter(this);
		mController.deregisterNodeSelectionListener(mSelection);
		mMain.deregisterMapTitleContributor(this);
		mMain.getMapModuleManager().removeListener(this);
		synchronized (LanSession.class) {
			SESSIONS.remove(mMap);
		}
		EncryptedNodes.setShared(mMap, false);
		mController = null;
		mMap = null;
		updateTitle();
	}

	/** Every node gets a fixed id, so all copies name nodes alike. */
	private void giveEveryNodeAnId() {
		register(mMap.getRootNode());
	}

	private void register(MindMapNode node) {
		mMap.getLinkRegistry().registerLinkTarget(node);
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			register((MindMapNode) it.next());
		}
	}

	protected String idOf(MindMapNode node) {
		return mMap == null ? "" : mMap.getLinkRegistry().registerLinkTarget(
				node);
	}

	/** The map as XML with every node's id (EDT). */
	protected String mapXml() throws Exception {
		giveEveryNodeAnId();
		StringWriter w = new StringWriter();
		((MindMapMapModel) mMap).getXml(w);
		return w.toString();
	}

	// ------------------------------------------------------------------
	// edits

	public ActionPair filterAction(ActionPair pair) {
		if (!mApplying && pair != null && mController != null) {
			try {
				localEdit(mController.marshall(pair.getDoAction()), mController
						.marshall(pair.getUndoAction()));
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
		}
		return pair;
	}

	/** A local edit to send (EDT). */
	protected abstract void localEdit(String doXml, String undoXml);

	/** Applies a remote edit without sending it again (EDT). */
	protected boolean apply(String doXml, String undoXml) {
		if (mController == null) {
			return false;
		}
		mApplying = true;
		try {
			ActionPair pair = new ActionPair(mController.unMarshall(doXml),
					mController.unMarshall(undoXml));
			return mController.doTransaction("collaboration", pair);
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
			return false;
		} finally {
			mApplying = false;
		}
	}

	// ------------------------------------------------------------------
	// pictures: sent with the map and with edits, under neutral names
	// ("fmshared:<content hash>.png"), never with local paths

	private static final String TOKEN = "fmshared:";
	/** <img src="..."> in map XML (pictures in node text). */
	private static final java.util.regex.Pattern IMG = java.util.regex.Pattern
			.compile("(<img\\b[^>]*?\\bsrc\\s*=\\s*\")([^\"]+)(\")",
					java.util.regex.Pattern.CASE_INSENSITIVE);
	/** The same, escaped inside an action's XML attribute. */
	private static final java.util.regex.Pattern IMG_ESCAPED = java.util.regex.Pattern
			.compile("(&lt;img\\b.*?\\bsrc\\s*=\\s*&quot;)(.*?)(&quot;)",
					java.util.regex.Pattern.CASE_INSENSITIVE);
	private File mCache;

	/**
	 * XML to send: local pictures replaced by neutral names, their bytes
	 * added to files (name to content).
	 */
	protected String outgoing(String xml, Map<String, byte[]> files) {
		File base = mMap != null && mMap.getFile() != null ? mMap.getFile()
				.getParentFile() : null;
		return replaceSources(replaceSources(xml, IMG, false, base, files),
				IMG_ESCAPED, true, base, files);
	}

	private static String replaceSources(String xml,
			java.util.regex.Pattern pattern, boolean escaped, File base,
			Map<String, byte[]> files) {
		java.util.regex.Matcher m = pattern.matcher(xml);
		StringBuffer out = new StringBuffer();
		while (m.find()) {
			String src = m.group(2);
			String token = token(escaped ? src.replace("&amp;", "&") : src,
					base, files);
			m.appendReplacement(out, java.util.regex.Matcher
					.quoteReplacement(m.group(1)
							+ (token != null ? token : src) + m.group(3)));
		}
		m.appendTail(out);
		return out.toString();
	}

	/** The neutral name of a local picture (bytes added), or null. */
	private static String token(String src, File base,
			Map<String, byte[]> files) {
		try {
			String lower = src.toLowerCase(java.util.Locale.ROOT);
			File file;
			if (lower.startsWith(TOKEN) || lower.startsWith("data:")
					|| lower.startsWith("http:") || lower.startsWith("https:")) {
				return null;
			} else if (lower.startsWith("file:")) {
				file = new File(new java.net.URI(src));
			} else {
				String path = java.net.URLDecoder.decode(src.replace("+",
						"%2B"), "UTF-8");
				file = base != null ? new File(base, path) : new File(path);
			}
			if (!file.isFile() || file.length() > 20 * 1024 * 1024) {
				return null;
			}
			byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
			byte[] h = MessageDigest.getInstance("SHA-256").digest(bytes);
			StringBuilder name = new StringBuilder(TOKEN);
			for (int i = 0; i < 16; i++) {
				name.append(String.format("%02x", h[i]));
			}
			String n = file.getName();
			int dot = n.lastIndexOf('.');
			if (dot > 0 && n.length() - dot <= 6) {
				name.append(n.substring(dot).toLowerCase(java.util.Locale.ROOT));
			}
			files.put(name.toString(), bytes);
			return name.toString();
		} catch (Exception e) {
			return null;
		}
	}

	/** Adds pictures to a message. */
	protected static LanMessage attach(LanMessage m, Map<String, byte[]> files) {
		int i = 0;
		for (Map.Entry<String, byte[]> f : files.entrySet()) {
			m.put("file" + i, f.getKey()).put("data" + i, java.util.Base64
					.getEncoder().encodeToString(f.getValue()));
			i++;
		}
		return m.put("files", i);
	}

	/** Copies the pictures of one message to another. */
	protected static LanMessage copyFiles(LanMessage from, LanMessage to) {
		long n = Math.max(0, from.getLong("files"));
		for (int i = 0; i < n; i++) {
			to.put("file" + i, from.get("file" + i)).put("data" + i, from
					.get("data" + i));
		}
		return to.put("files", n);
	}

	/**
	 * Received XML for this copy: the message's pictures saved in a private
	 * folder and their neutral names replaced by these files.
	 */
	protected String incoming(String xml, LanMessage m) {
		long n = Math.max(0, m.getLong("files"));
		for (int i = 0; i < n; i++) {
			String token = m.get("file" + i);
			if (!token.startsWith(TOKEN)
					|| !token.substring(TOKEN.length()).matches(
							"[0-9a-f]{32}(\\.[a-z0-9]{1,5})?")) {
				continue; // only names made by FreeBranch
			}
			try {
				File file = new File(cache(), token.substring(TOKEN.length()));
				if (!file.exists()) {
					java.nio.file.Files.write(file.toPath(), java.util.Base64
							.getDecoder().decode(m.get("data" + i)));
				}
				xml = xml.replace(token, file.toURI().toString());
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
		}
		return xml;
	}

	/**
	 * After the map was saved: the pictures received in this session are
	 * copied next to it ("&lt;map&gt;_files", as for pasted pictures) and
	 * linked relative to the map, so that the saved copy does not depend on
	 * the session's private folder. Node texts and notes are changed through
	 * the controller.
	 *
	 * @return the number of changed texts (then the map needs saving again).
	 */
	protected int movePicturesNextToMap(MindMapController controller) {
		File mapFile = controller.getMap().getFile();
		if (mapFile == null || mCache == null) {
			return 0;
		}
		int[] changed = new int[1];
		movePictures(controller, controller.getMap().getRootNode(), mapFile,
				changed);
		return changed[0];
	}

	private void movePictures(MindMapController controller, MindMapNode node,
			File mapFile, int[] changed) {
		String text = node.getText();
		String moved = localPictures(text, mapFile);
		if (moved != text) {
			controller.setNodeText(node, moved);
			changed[0]++;
		}
		String note = node.getNoteText();
		String movedNote = localPictures(note, mapFile);
		if (movedNote != note) {
			controller.setNoteText(node, movedNote);
			changed[0]++;
		}
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			movePictures(controller, (MindMapNode) it.next(), mapFile, changed);
		}
	}

	/** html with pictures of the session folder moved; html itself if none. */
	private String localPictures(String html, File mapFile) {
		if (html == null || html.toLowerCase().indexOf("<img") < 0) {
			return html;
		}
		java.util.regex.Matcher m = IMG.matcher(html);
		StringBuffer result = new StringBuffer();
		boolean any = false;
		while (m.find()) {
			String replacement = m.group(0);
			File received = receivedPicture(m.group(2));
			if (received != null) {
				try {
					File folder = freebranch.modes.mindmapmode.actions.PastedImages
							.imageFolder(mapFile);
					folder.mkdirs();
					File target = new File(folder, received.getName());
					if (!target.exists()) {
						java.nio.file.Files.copy(received.toPath(),
								target.toPath());
					}
					replacement = m.group(1)
							+ freebranch.main.Tools.fileToRelativeUrlString(
									target, mapFile) + m.group(3);
					any = true;
				} catch (Exception e) {
					freebranch.main.Resources.getInstance().logException(e);
				}
			}
			m.appendReplacement(result, java.util.regex.Matcher
					.quoteReplacement(replacement));
		}
		m.appendTail(result);
		return any ? result.toString() : html;
	}

	/** The file of a picture received in this session, or null. */
	private File receivedPicture(String src) {
		if (!src.toLowerCase().startsWith("file:")) {
			return null;
		}
		try {
			File file = new File(new java.net.URI(src)).getCanonicalFile();
			return file.isFile()
					&& file.getParentFile().equals(mCache.getCanonicalFile()) ? file
					: null;
		} catch (Exception e) {
			return null;
		}
	}

	/** The folder for received pictures of this session. */
	private File cache() {
		if (mCache == null) {
			mCache = new File(new File(mMain.getFrame().getFreeBranchDirectory(),
					"shared"), mMyId.replaceAll("[^A-Za-z0-9-]", ""));
			mCache.mkdirs();
		}
		return mCache;
	}

	/** Node text without picture locations (they differ per copy). */
	private static String withoutSources(String text) {
		return text == null ? "" : IMG.matcher(text).replaceAll("$1$3");
	}

	// ------------------------------------------------------------------
	// fingerprint: same map content gives the same hash on every copy

	protected String fingerprint() {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			StringBuilder b = new StringBuilder();
			describe(mMap.getRootNode(), b);
			byte[] h = md.digest(b.toString().getBytes(StandardCharsets.UTF_8));
			StringBuilder hex = new StringBuilder();
			for (int i = 0; i < 12; i++) {
				hex.append(String.format("%02x", h[i]));
			}
			return hex.toString();
		} catch (Exception e) {
			return "";
		}
	}

	private void describe(MindMapNode n, StringBuilder b) {
		b.append('{').append(idOf(n)).append('\u0001').append(
				withoutSources(n.getText()))
				.append('\u0001').append(n.getNoteText()).append('\u0001')
				.append(n.getLink());
		NodeAttributeTableModel a = n.getAttributes();
		for (int i = 0; a != null && i < a.getRowCount(); i++) {
			b.append('\u0002').append(a.getName(i)).append('=').append(
					a.getValue(i));
		}
		for (Object icon : n.getIcons()) {
			b.append('\u0003').append(((MindIcon) icon).getName());
		}
		for (ListIterator it = n.childrenUnfolded(); it.hasNext();) {
			describe((MindMapNode) it.next(), b);
		}
		b.append('}');
	}

	// ------------------------------------------------------------------
	// people and presence

	/** "id|color|host|name" lines. */
	protected static String encodePeople(Iterable<Person> people) {
		StringBuilder b = new StringBuilder();
		for (Person p : people) {
			b.append(p.id).append('|').append(p.color).append('|').append(
					p.host ? "1" : "0").append('|').append(
					p.name.replace('\n', ' ')).append('\n');
		}
		return b.toString();
	}

	protected void setPeople(String encoded) {
		mPeople.clear();
		for (String line : encoded.split("\n")) {
			String[] p = line.split("\\|", 4);
			if (p.length == 4) {
				try {
					mPeople.put(p[0], new Person(p[0], p[3], Integer
							.parseInt(p[1]), "1".equals(p[2])));
				} catch (NumberFormatException e) {
					// skip
				}
			}
		}
		// drop the dots of people who left
		for (String id : new ArrayList<>(mPresence.keySet())) {
			if (!mPeople.containsKey(id)) {
				showPresence(id, null);
			}
		}
		updateTitle();
	}

	public List<Person> people() {
		return new ArrayList<>(mPeople.values());
	}

	/** The local selection changed (EDT). */
	protected abstract void selected(String nodeId);

	/** Shows where someone is (null: nowhere) (EDT). */
	protected void showPresence(String personId, String nodeId) {
		if (mMap == null || mMyId.equals(personId)) {
			return;
		}
		String key = "lan-" + personId;
		String old = mPresence.remove(personId);
		if (old != null) {
			MindMapNode n = mMap.getLinkRegistry().getTargetForId(old);
			if (n != null) {
				n.setStateIcon(key, null);
				mController.nodeRefresh(n);
			}
		}
		Person person = mPeople.get(personId);
		if (nodeId == null || person == null) {
			return;
		}
		MindMapNode n = mMap.getLinkRegistry().getTargetForId(nodeId);
		if (n != null) {
			mPresence.put(personId, nodeId);
			n.setStateIcon(key, dot(person.color));
			mController.nodeRefresh(n);
		}
	}

	private void clearPresence() {
		for (String id : new ArrayList<>(mPresence.keySet())) {
			showPresence(id, null);
		}
	}

	static ImageIcon dot(int rgb) {
		int s = 12;
		BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = img.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(new Color(rgb));
		g.fillOval(1, 1, s - 2, s - 2);
		g.setColor(Color.WHITE);
		g.drawOval(1, 1, s - 3, s - 3);
		g.dispose();
		return new ImageIcon(img);
	}

	// ------------------------------------------------------------------
	// title and closing

	protected void updateTitle() {
		// nothing to update when no map is open any more
		if (mMain.getMapModuleManager().getMapModule() != null) {
			mMain.getMapModuleManager().updateMapModuleName();
		}
	}

	public String getMapTitle(String pOldTitle, MapModule pMapModule,
			MindMap pModel) {
		if (pModel == null || pModel != mMap) {
			return pOldTitle;
		}
		return pOldTitle
				+ "  · "
				+ MessageFormat.format(mMain.getResourceString(isHost() ? "lan_title_host"
						: "lan_title_guest"), Integer.valueOf(Math.max(1,
						mPeople.size())));
	}

	public abstract boolean isHost();

	/** Ends the session from this side (EDT). */
	public abstract void leave();

	/** Shows a message without blocking the caller. */
	protected void tell(final String key, final Object... args) {
		SwingUtilities.invokeLater(() -> javax.swing.JOptionPane
				.showMessageDialog(mMain.getFrame().getJFrame(), MessageFormat
						.format(mMain.getResourceString(key), args), mMain
						.getResourceString("lan_menu"),
						javax.swing.JOptionPane.INFORMATION_MESSAGE));
	}

	protected boolean ended() {
		return mEnded;
	}

	protected void markEnded() {
		mEnded = true;
	}

	public boolean isMapModuleChangeAllowed(MapModule oldMapModule,
			Mode oldMode, MapModule newMapModule, Mode newMode) {
		return true;
	}

	public void beforeMapModuleChange(MapModule oldMapModule, Mode oldMode,
			MapModule newMapModule, Mode newMode) {
	}

	public void afterMapClose(MapModule oldMapModule, Mode oldMode) {
		if (!mReplacing && mMap != null && oldMapModule != null
				&& oldMapModule.getModel() == mMap) {
			// the shared map was closed
			leave();
		}
	}

	public void afterMapModuleChange(MapModule oldMapModule, Mode oldMode,
			MapModule newMapModule, Mode newMode) {
	}

	public void numberOfOpenMapInformation(int number, int pIndex) {
	}

	// ------------------------------------------------------------------
	// opening a map received from the host (EDT)

	/** Opens map XML as a new, unsaved map and returns its controller. */
	protected MindMapController openMap(String xml, String title)
			throws Exception {
		File dir = new File(mMain.getFrame().getFreeBranchDirectory());
		String safe = title.replaceAll("[\\\\/:*?\"<>|]+", " ").trim();
		File temp = new File(dir, (safe.isEmpty() ? "shared" : safe)
				+ ".mm");
		for (int i = 2; temp.exists(); i++) {
			temp = new File(dir, (safe.isEmpty() ? "shared" : safe) + " " + i
					+ ".mm");
		}
		try {
			try (Writer out = new OutputStreamWriter(new FileOutputStream(temp),
					StandardCharsets.UTF_8)) {
				out.write(xml);
			}
			MindMapController current = (MindMapController) mMain
					.getModeController();
			ModeController loaded = current.load(temp);
			MindMap map = loaded.getMap();
			String entry = map.getRestorable();
			if (map instanceof MindMapMapModel) {
				// not the temporary file: Save asks where to put it
				((MindMapMapModel) map).restoreFromBackup(null);
			}
			// the tab shows the host's map name
			MapModule module = mMain.getMapModuleManager().getMapModule();
			if (module != null && module.getModel() == map && !safe.isEmpty()) {
				module.setName(safe);
			}
			mMain.getMapModuleManager().updateMapModuleName();
			mMain.getLastOpenedList().remove(entry);
			return (MindMapController) loaded;
		} finally {
			temp.delete();
		}
	}

	/** Closes the module showing the given map (EDT). */
	protected void closeMap(MindMap map) {
		MapModuleManager manager = mMain.getMapModuleManager();
		MapModule current = manager.getMapModule();
		for (Object o : manager.getMapModuleVector()) {
			MapModule module = (MapModule) o;
			if (module.getModel() == map) {
				manager.changeToMapModule(module);
				mMain.close(true);
				break;
			}
		}
		if (current != null && current.getModel() != map) {
			manager.changeToMapModule(current);
		}
	}
}
