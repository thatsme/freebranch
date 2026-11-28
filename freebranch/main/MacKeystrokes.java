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
package freebranch.main;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * macOS: the default shortcuts use Command where the other systems use
 * Control (Cmd+Z, Cmd+C, Cmd+Shift+P, ...). Only the defaults of
 * freebranch.properties change: shortcuts the user set in the preferences
 * stay as they are.
 *
 * Kept with Control: shortcuts that would become a Command combination
 * macOS uses itself (Cmd+Q quits, Cmd+H hides the program, Cmd+Space is
 * Spotlight, Cmd+Option+M minimizes all windows, Cmd+F1...F12 are system
 * functions such as VoiceOver). Redo becomes Cmd+Shift+Z, the macOS
 * convention, instead of Cmd+Y.
 */
public final class MacKeystrokes {

	private static final String PREFIX = "keystroke";
	private static final Pattern CONTROL = Pattern.compile("\\bcontrol\\b");
	private static final Pattern FUNCTION_KEY = Pattern.compile("\\bF\\d{1,2}$");

	/** Command combinations macOS keeps for itself. */
	private static final Set<String> RESERVED = new HashSet<>(Arrays.asList(
			"meta Q", "meta H", "meta alt H", "meta M", "meta alt M",
			"meta SPACE", "meta alt SPACE", "meta TAB", "meta BACK_QUOTE",
			"meta alt ESCAPE", "meta alt D", "meta shift 3", "meta shift 4",
			"meta shift 5", "meta shift Q", "meta ctrl Q", "meta ctrl F"));

	private MacKeystrokes() {
	}

	/** Changes the default shortcuts in pDefaults to their macOS form. */
	public static void apply(Properties pDefaults) {
		for (String key : pDefaults.stringPropertyNames()) {
			if (key.startsWith(PREFIX)) {
				String value = pDefaults.getProperty(key);
				String mac = toMac(key, value);
				if (!mac.equals(value)) {
					pDefaults.setProperty(key, mac);
				}
			}
		}
	}

	/** The macOS form of one default shortcut (unchanged if it has none). */
	public static String toMac(String pKey, String pValue) {
		String value = pValue == null ? "" : pValue.trim();
		if (!CONTROL.matcher(value).find()) {
			return pValue;
		}
		if ("keystroke_redo".equals(pKey) && "control Y".equals(value)) {
			return "meta shift Z";
		}
		if (FUNCTION_KEY.matcher(value).find()) {
			return pValue;
		}
		String mac = CONTROL.matcher(value).replaceAll("meta");
		return RESERVED.contains(mac) ? pValue : mac;
	}
}
