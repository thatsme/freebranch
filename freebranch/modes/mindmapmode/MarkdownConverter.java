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

package freebranch.modes.mindmapmode;

import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import freebranch.main.HtmlTools;
import freebranch.modes.MindMapNode;

/**
 * Converts between maps and Markdown.
 * <p>
 * Export: the root is the "#" title, its children "##" and their children
 * "###" headings; deeper nodes are nested "-" lists. Notes become paragraphs,
 * links [text](url), pictures ![](src).
 * <p>
 * Import (and pasting Markdown): headings and nested lists become branches,
 * other text becomes the note of the item above it. Links and pictures are
 * kept; emphasis markers are removed.
 */
public final class MarkdownConverter {

	/** Map levels shown as headings (#, ##, ###); deeper ones as lists. */
	private static final int HEADING_LEVELS = 3;

	private static final Pattern HEADING = Pattern
			.compile("^(#{1,6})\\s+(.*?)\\s*#*\\s*$");
	private static final Pattern BULLET = Pattern
			.compile("^(\\s*)(?:[-*+]|\\d+[.)])\\s+(.*)$");
	private static final Pattern FENCE = Pattern.compile("^\\s*(```|~~~).*$");
	private static final Pattern LINK_ONLY = Pattern
			.compile("^\\[(.*)\\]\\((\\S+?)(?:\\s+\"[^\"]*\")?\\)$");
	private static final Pattern IMAGE_ONLY = Pattern
			.compile("^!\\[(.*?)\\]\\((\\S+?)(?:\\s+\"[^\"]*\")?\\)$");
	private static final Pattern INLINE_LINK = Pattern
			.compile("!?\\[([^\\]]*)\\]\\(([^)\\s]+)[^)]*\\)");
	/** Tags after which text continues on a new line or cell. */
	private static final Pattern BLOCK_END = Pattern.compile(
			"<(br|/p|/tr|/td|/th|/li|/div|/h[1-6])\\b[^>]*>",
			Pattern.CASE_INSENSITIVE);
	/** A table row: | a | b | */
	private static final Pattern TABLE_ROW = Pattern
			.compile("^\\s*\\|(.*)\\|\\s*$");
	/** A property line of a list item: **Name:** value */
	private static final Pattern PROPERTY_LINE = Pattern
			.compile("^\\s*\\*\\*(.+?):\\*\\*\\s*(.*)$");
	private static final Pattern IMG_SRC = Pattern.compile(
			"<img[^>]*\\ssrc\\s*=\\s*[\"']([^\"']+)[\"']",
			Pattern.CASE_INSENSITIVE);

	private MarkdownConverter() {
	}

	// ------------------------------------------------------------------
	// export

	/** The whole branch below (and including) node as Markdown. */
	public static String toMarkdown(MindMapNode node) {
		StringBuilder out = new StringBuilder();
		write(node, 0, out);
		return out.toString().replaceAll("\n{3,}", "\n\n").trim() + "\n";
	}

	private static void write(MindMapNode node, int level, StringBuilder out) {
		String text = inline(node);
		String note = noteText(node);
		if (level < HEADING_LEVELS) {
			out.append('\n');
			for (int i = 0; i <= level; i++) {
				out.append('#');
			}
			out.append(' ').append(text).append("\n\n");
			List props = properties(node);
			if (!props.isEmpty()) {
				// properties as a small table under the heading
				out.append("| Property | Value |\n| --- | --- |\n");
				for (int i = 0; i < props.size(); i++) {
					String[] p = (String[]) props.get(i);
					out.append("| ").append(cell(p[0])).append(" | ")
							.append(cell(p[1])).append(" |\n");
				}
				out.append('\n');
			}
			if (note.length() > 0) {
				out.append(note).append("\n\n");
			}
		} else {
			String indent = indent(level - HEADING_LEVELS);
			out.append(indent).append("- ").append(text).append('\n');
			List props = properties(node);
			for (int i = 0; i < props.size(); i++) {
				String[] p = (String[]) props.get(i);
				out.append(indent).append("  **").append(escape(p[0]))
						.append(":** ").append(escape(p[1])).append('\n');
			}
			if (note.length() > 0) {
				String[] lines = note.split("\n");
				for (int i = 0; i < lines.length; i++) {
					out.append(indent).append("  ").append(lines[i])
							.append('\n');
				}
			}
		}
		for (ListIterator it = node.childrenUnfolded(); it.hasNext();) {
			write((MindMapNode) it.next(), level + 1, out);
		}
		if (level == HEADING_LEVELS - 1 && node.hasChildren()) {
			out.append('\n');
		}
	}

	/** The node's properties as {name, stored value}, non-empty only. */
	private static List properties(MindMapNode node) {
		List result = new ArrayList();
		freebranch.modes.attributes.NodeAttributeTableModel attributes = node
				.getAttributes();
		if (attributes == null) {
			return result;
		}
		for (int i = 0; i < attributes.getRowCount(); i++) {
			Object v = attributes.getValue(i);
			String value = v == null ? "" : oneLine(v.toString());
			if (value.length() > 0
					&& !freebranch.modes.attributes.MapSettings
							.isSetting(attributes.getName(i))) {
				result.add(new String[] {
						oneLine(String.valueOf(attributes.getName(i))), value });
			}
		}
		return result;
	}

	/** Text for a table cell ("|" escaped). */
	private static String cell(String s) {
		return s.replace("|", "\\|");
	}

	/** Node text as one line of Markdown (with link or picture). */
	private static String inline(MindMapNode node) {
		String raw = node.getText();
		// htmlToPlain keeps line breaks of formatted nodes (tables, <br>),
		// so words do not run together when joined to one line
		String plain = oneLine(raw != null && raw.trim().startsWith("<html>")
				? HtmlTools.htmlToPlain(BLOCK_END.matcher(raw).replaceAll("$0 "))
				: node.getPlainTextContent());
		String text = escape(plain);
		if (plain.length() == 0 && raw != null) {
			Matcher img = IMG_SRC.matcher(raw);
			if (img.find()) {
				text = "![](" + img.group(1).replace(" ", "%20") + ")";
			}
		}
		String link = node.getLink();
		if (link != null && link.length() > 0) {
			text = "[" + (plain.length() > 0 ? text : link) + "]("
					+ link.replace(" ", "%20") + ")";
		}
		return text;
	}

	private static String noteText(MindMapNode node) {
		String note = node.getNoteText();
		if (note == null) {
			return "";
		}
		String plain = HtmlTools.htmlToPlain(note).replace("\r", "");
		plain = plain.replaceAll("[ \t]+\n", "\n").replaceAll("\n{3,}", "\n\n");
		// each line escaped: "- x" or "# x" in a note must stay text
		String[] lines = plain.trim().split("\n");
		StringBuilder escaped = new StringBuilder();
		for (int i = 0; i < lines.length; i++) {
			if (i > 0) {
				escaped.append('\n');
			}
			escaped.append(escape(lines[i].trim()));
		}
		return escaped.toString();
	}

	private static String oneLine(String s) {
		return s == null ? "" : s.replaceAll("\\s+", " ").trim();
	}

	/** Escapes characters Markdown would otherwise interpret. */
	static String escape(String text) {
		String s = text.replace("\\", "\\\\").replace("*", "\\*")
				.replace("`", "\\`").replace("[", "\\[").replace("]", "\\]");
		// a leading "#", "-", "+" or "1." would start a heading or list
		if (s.matches("^(#|[-+]\\s|\\d+[.)]\\s).*")) {
			s = "\\" + s;
		}
		return s;
	}

	private static String indent(int depth) {
		StringBuilder s = new StringBuilder();
		for (int i = 0; i < depth; i++) {
			s.append("  ");
		}
		return s.toString();
	}

	// ------------------------------------------------------------------
	// import

	/** One branch read from Markdown. */
	static final class Item {
		final int depth;
		final String text;
		String link;
		String image;
		/** Properties as {name, value}. */
		final List properties = new ArrayList();
		final StringBuilder note = new StringBuilder();
		final List children = new ArrayList();

		Item(int depth, String text) {
			this.depth = depth;
			this.text = text;
		}
	}

	/**
	 * True if the text uses Markdown headings or list markers (plain indented
	 * text is pasted the classic way).
	 */
	public static boolean looksLikeMarkdown(String text) {
		String[] lines = text.replace("\r", "").split("\n");
		for (int i = 0; i < lines.length; i++) {
			if (HEADING.matcher(lines[i]).matches()
					|| BULLET.matcher(lines[i]).matches()) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Markdown as FreeBranch node XML: one &lt;node&gt; per top-level item (for
	 * pasting).
	 */
	public static String toNodesXml(String markdown) {
		List roots = parse(markdown);
		StringBuilder xml = new StringBuilder();
		for (int i = 0; i < roots.size(); i++) {
			appendXml((Item) roots.get(i), xml);
		}
		return xml.toString();
	}

	/**
	 * Markdown as a complete map. A single top-level item becomes the root;
	 * otherwise a root with the given title holds them.
	 */
	public static String toMapXml(String markdown, String title) {
		List roots = parse(markdown);
		StringBuilder xml = new StringBuilder("<map version=\"1.0.1\">");
		if (roots.size() == 1) {
			appendXml((Item) roots.get(0), xml);
		} else {
			Item root = new Item(-1, title);
			root.children.addAll(roots);
			appendXml(root, xml);
		}
		return xml.append("</map>").toString();
	}

	/** Parses Markdown into top-level items with their children. */
	static List parse(String markdown) {
		String[] lines = markdown.replace("\r", "").split("\n");
		int minHeading = 7;
		for (int i = 0; i < lines.length; i++) {
			Matcher h = HEADING.matcher(lines[i]);
			if (h.matches()) {
				minHeading = Math.min(minHeading, h.group(1).length());
			}
		}
		List flat = new ArrayList();
		int headingDepth = -1; // depth of the current heading
		List indents = new ArrayList(); // indentation of open list levels
		Item last = null;
		boolean inFence = false;
		int tableRow = -1; // row of a property table under last, or -1
		for (int i = 0; i < lines.length; i++) {
			String line = lines[i].replace("\t", "    ");
			if (FENCE.matcher(line).matches()) {
				inFence = !inFence;
				continue;
			}
			if (inFence) {
				if (last != null) {
					appendNote(last, line, true);
				}
				continue;
			}
			Matcher h = HEADING.matcher(line);
			Matcher b = BULLET.matcher(line);
			Matcher row = TABLE_ROW.matcher(line);
			Matcher property = PROPERTY_LINE.matcher(line);
			if (row.matches() && last != null
					&& (tableRow >= 0 || last.note.length() == 0)) {
				// a two-column table right under an item holds its
				// properties (first row: header, second: separator)
				tableRow++;
				String[] cells = cells(row.group(1));
				if (tableRow >= 2 && cells.length == 2
						&& cells[0].length() > 0) {
					last.properties.add(cells);
				} else if (tableRow >= 2 || cells.length != 2) {
					appendNote(last, line.trim(), true);
				}
				continue;
			}
			tableRow = -1;
			if (property.matches() && !b.matches() && last != null
					&& last.note.length() == 0) {
				last.properties.add(new String[] { plain(property.group(1)),
						plain(property.group(2)) });
				continue;
			}
			if (h.matches()) {
				headingDepth = h.group(1).length() - minHeading;
				indents.clear();
				last = item(headingDepth, h.group(2));
				flat.add(last);
			} else if (b.matches()) {
				int width = b.group(1).length();
				while (!indents.isEmpty()
						&& ((Integer) indents.get(indents.size() - 1))
								.intValue() > width) {
					indents.remove(indents.size() - 1);
				}
				if (indents.isEmpty()
						|| ((Integer) indents.get(indents.size() - 1))
								.intValue() < width) {
					indents.add(new Integer(width));
				}
				last = item(headingDepth + indents.size(), b.group(2));
				flat.add(last);
			} else if (line.trim().length() == 0) {
				if (last != null && last.note.length() > 0) {
					last.note.append('\n');
				}
			} else if (line.matches("^\\s*([-*_]\\s*){3,}$")) {
				continue; // horizontal rule
			} else {
				if (last == null) {
					// text before any heading or list: a node of its own
					last = item(Math.max(0, headingDepth), line.trim());
					flat.add(last);
				} else {
					appendNote(last, line.trim(), false);
				}
			}
		}
		return tree(flat);
	}

	private static Item item(int depth, String markdown) {
		String text = markdown.trim();
		Matcher image = IMAGE_ONLY.matcher(text);
		if (image.matches()) {
			Item it = new Item(depth, plain(image.group(1)));
			it.image = image.group(2);
			return it;
		}
		Matcher link = LINK_ONLY.matcher(text);
		if (link.matches()) {
			Item it = new Item(depth, plain(link.group(1)));
			it.link = link.group(2);
			return it;
		}
		Item it = new Item(depth, plain(text));
		// a link inside the text: keep the first one as the node's link
		Matcher inner = INLINE_LINK.matcher(text);
		if (inner.find() && !inner.group(0).startsWith("!")) {
			it.link = inner.group(2);
		}
		return it;
	}

	/** The cells of a table row ("\|" is a pipe inside a cell). */
	private static String[] cells(String inner) {
		String[] parts = inner.split("(?<!\\\\)\\|", -1);
		for (int i = 0; i < parts.length; i++) {
			parts[i] = parts[i].trim().replace("\\|", "|");
		}
		return parts;
	}

	/** Markdown inline text to plain text. */
	static String plain(String markdown) {
		String s = INLINE_LINK.matcher(markdown).replaceAll("$1");
		s = s.replaceAll("(\\*\\*|__)(.+?)\\1", "$2");
		s = s.replaceAll("(?<![\\w*])\\*(?!\\s)(.+?)(?<!\\s)\\*(?![\\w*])", "$1");
		s = s.replaceAll("(?<!\\w)_(?!\\s)(.+?)(?<!\\s)_(?!\\w)", "$1");
		s = s.replaceAll("~~(.+?)~~", "$1");
		s = s.replaceAll("`([^`]*)`", "$1");
		s = s.replaceAll("\\\\([\\\\`*_{}\\[\\]()#+\\-.!>])", "$1");
		return s.trim();
	}

	private static void appendNote(Item item, String line, boolean verbatim) {
		if (item.note.length() > 0
				&& item.note.charAt(item.note.length() - 1) != '\n') {
			item.note.append(verbatim ? "\n" : " ");
		}
		item.note.append(verbatim ? line : plain(line));
	}

	/** Builds the hierarchy from items in document order. */
	private static List tree(List flat) {
		List roots = new ArrayList();
		List stack = new ArrayList();
		for (int i = 0; i < flat.size(); i++) {
			Item item = (Item) flat.get(i);
			while (!stack.isEmpty()
					&& ((Item) stack.get(stack.size() - 1)).depth >= item.depth) {
				stack.remove(stack.size() - 1);
			}
			if (stack.isEmpty()) {
				roots.add(item);
			} else {
				((Item) stack.get(stack.size() - 1)).children.add(item);
			}
			stack.add(item);
		}
		return roots;
	}

	private static void appendXml(Item item, StringBuilder xml) {
		xml.append("<node");
		if (item.image != null) {
			xml.append(" TEXT=\"")
					.append(attr("<html><body><img src=\"" + item.image
							+ "\"/></body></html>")).append('"');
		} else {
			xml.append(" TEXT=\"").append(attr(item.text)).append('"');
		}
		if (item.link != null) {
			xml.append(" LINK=\"").append(attr(item.link)).append('"');
		}
		xml.append('>');
		for (int i = 0; i < item.properties.size(); i++) {
			String[] p = (String[]) item.properties.get(i);
			xml.append("<attribute NAME=\"").append(attr(p[0]))
					.append("\" VALUE=\"").append(attr(p[1])).append("\"/>");
		}
		String note = item.note.toString().trim();
		if (note.length() > 0) {
			xml.append("<richcontent TYPE=\"NOTE\"><html><head/><body>");
			String[] paragraphs = note.split("\n\\s*\n");
			for (int i = 0; i < paragraphs.length; i++) {
				xml.append("<p>")
						.append(text(paragraphs[i].trim()).replace("\n",
								"<br/>")).append("</p>");
			}
			xml.append("</body></html></richcontent>");
		}
		for (int i = 0; i < item.children.size(); i++) {
			appendXml((Item) item.children.get(i), xml);
		}
		xml.append("</node>");
	}

	private static String text(String s) {
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	private static String attr(String s) {
		return text(s).replace("\"", "&quot;").replace("\n", "&#xa;");
	}
}
