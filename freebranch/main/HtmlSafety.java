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
package freebranch.main;

import java.awt.Image;
import java.awt.Toolkit;
import java.net.URL;
import java.util.Dictionary;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Node and note HTML is drawn by Swing, which loads pictures, style sheets
 * and background images on its own as soon as the text is shown, without a
 * click. In a map from someone else that could make every viewer fetch a web
 * address (a tracking pixel) or a file on another computer
 * (\\server\share\x.png, which makes Windows sign in to that computer).
 * Only files on this computer are loaded, or on the computer the map itself
 * is stored on; everything else is shown as a missing picture.
 */
public final class HtmlSafety {

	/** The document property Swing's ImageView takes pictures from. */
	public static final String IMAGE_CACHE = "imageCache";

	private static final Pattern LINK_TAG = Pattern.compile("(?is)<link\\b[^>]*>");
	private static final Pattern CSS_IMPORT = Pattern.compile("(?is)@import\\b[^;<]*;?");
	private static final Pattern CSS_URL = Pattern.compile(
			"(?is)url\\(\\s*(['\"]?)([^'\")]*)\\1\\s*\\)");
	private static final Pattern URL_ATTRIBUTE = Pattern.compile(
			"(?is)(\\b(?:src|background|lowsrc|dynsrc)\\s*=\\s*)(\"[^\"]*\"|'[^']*'|[^\\s>]+)");
	private static final Pattern BACKGROUND_ATTRIBUTE = Pattern.compile(
			"(?is)(\\bbackground\\s*=\\s*)(\"[^\"]*\"|'[^']*'|[^\\s>]+)");

	private HtmlSafety() {
	}

	/** Whether the picture or style sheet at pTarget may be loaded. */
	public static boolean mayLoad(String pTarget, URL pBase) {
		String target = HtmlTools.unescapeHTMLUnicodeEntity(HtmlTools
				.toXMLUnescapedText(pTarget.trim()));
		if (target.isEmpty()) {
			return true;
		}
		URL url;
		try {
			url = pBase != null ? new URL(pBase, target) : new URL(target);
		} catch (Exception e) {
			// relative without a base: Swing cannot load it either
			return !target.contains(":") && !target.startsWith("//")
					&& !target.startsWith("\\\\");
		}
		return mayLoad(url, pBase);
	}

	static boolean mayLoad(URL url, URL pBase) {
		LinkSafety.Kind kind = LinkSafety.kindOf(url);
		if (kind == LinkSafety.Kind.LOCAL_FILE) {
			return true;
		}
		if (kind == LinkSafety.Kind.NETWORK_FILE && pBase != null
				&& "file".equalsIgnoreCase(url.getProtocol())
				&& LinkSafety.kindOf(pBase) == LinkSafety.Kind.NETWORK_FILE) {
			// the map itself is on that computer: nothing new is revealed
			return sameServer(url, pBase);
		}
		return false;
	}

	private static boolean sameServer(URL a, URL b) {
		String sa = server(a), sb = server(b);
		return sa != null && sa.equalsIgnoreCase(sb);
	}

	private static String server(URL u) {
		if (u.getHost() != null && !u.getHost().isEmpty()) {
			return u.getHost();
		}
		String p = u.getPath() == null ? "" : u.getPath().replace('\\', '/');
		while (p.startsWith("/")) {
			p = p.substring(1);
		}
		int slash = p.indexOf('/');
		return slash > 0 ? p.substring(0, slash) : null;
	}

	/**
	 * The HTML as it is shown: style sheet links and imports removed, and
	 * every picture, background or CSS url() that may not be loaded emptied.
	 * Only for display; the map keeps its text.
	 */
	public static String forDisplay(String pHtml, URL pBase) {
		return filter(pHtml, pBase, URL_ATTRIBUTE);
	}

	/**
	 * For an HTML editor whose document has imageCache(): as forDisplay, but
	 * picture sources (src) stay as they are, so that an edited text keeps
	 * them; the image cache keeps them from loading.
	 */
	public static String forEditor(String pHtml, URL pBase) {
		return filter(pHtml, pBase, BACKGROUND_ATTRIBUTE);
	}

	private static String filter(String pHtml, URL pBase, Pattern pAttributes) {
		if (pHtml == null || pHtml.indexOf('<') < 0) {
			return pHtml;
		}
		String html = LINK_TAG.matcher(pHtml).replaceAll("");
		html = CSS_IMPORT.matcher(html).replaceAll("");
		html = replace(CSS_URL, html, m -> mayLoad(m.group(2), pBase) ? m
				.group() : "none");
		return replace(pAttributes, html, m -> {
			String value = m.group(2);
			String bare = value.startsWith("\"") || value.startsWith("'") ? value
					.substring(1, value.length() - 1) : value;
			return mayLoad(bare, pBase) ? m.group() : m.group(1) + "\"\"";
		});
	}

	private interface Rewrite {
		String apply(Matcher m);
	}

	private static String replace(Pattern p, String s, Rewrite r) {
		Matcher m = p.matcher(s);
		StringBuffer out = new StringBuffer(s.length());
		while (m.find()) {
			m.appendReplacement(out, Matcher.quoteReplacement(r.apply(m)));
		}
		m.appendTail(out);
		return out.toString();
	}

	/**
	 * For a JEditorPane's document (put as property IMAGE_CACHE): Swing's
	 * ImageView then takes every picture from here and never loads one
	 * itself. Pictures that may be loaded are read here; others stay
	 * missing. pBase is the address of the map.
	 */
	public static Dictionary<Object, Object> imageCache(final URL pBase) {
		return new Dictionary<Object, Object>() {
			private final Hashtable<Object, Object> mLoaded = new Hashtable<>();

			public Object get(Object key) {
				if (!(key instanceof URL)) {
					return null;
				}
				Object image = mLoaded.get(key);
				if (image == null && mayLoad((URL) key, pBase)) {
					Image loaded = Toolkit.getDefaultToolkit().createImage(
							(URL) key);
					if (loaded != null) {
						mLoaded.put(key, loaded);
						image = loaded;
					}
				}
				return image;
			}

			public Object put(Object key, Object value) {
				return mLoaded.put(key, value);
			}

			public Object remove(Object key) {
				return mLoaded.remove(key);
			}

			public int size() {
				return mLoaded.size();
			}

			public boolean isEmpty() {
				return mLoaded.isEmpty();
			}

			public Enumeration<Object> keys() {
				return mLoaded.keys();
			}

			public Enumeration<Object> elements() {
				return mLoaded.elements();
			}
		};
	}
}
