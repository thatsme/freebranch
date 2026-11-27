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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One message of the shared map protocol: a type and text fields. Encoded
 * as type, field count, then name/value pairs (UTF-8, length-prefixed, no
 * size limit apart from the frame limit).
 */
public final class LanMessage {

	// host -> guest, not encrypted: protocol, salt, challenge, title
	public static final String HELLO = "HELLO";
	// host -> guest, not encrypted: the password did not match
	public static final String DENIED = "DENIED";
	// guest -> host: name, challenge (proves the password)
	public static final String JOIN = "JOIN";
	// host -> guest: you (id, color), seq, map (XML), title
	public static final String WELCOME = "WELCOME";
	// guest -> host: an edit (do, undo)
	public static final String EDIT = "EDIT";
	// host -> all: an ordered edit (seq, author, do, undo)
	public static final String ACTION = "ACTION";
	// host -> all: who is in the session (people: id|color|name lines)
	public static final String PEOPLE = "PEOPLE";
	// any -> host -> all: someone's selected node (id, node)
	public static final String PRESENCE = "PRESENCE";
	// host -> all: fingerprint of the map after seq (seq, hash)
	public static final String CHECK = "CHECK";
	// guest -> host: my copy differs, send the map
	public static final String RESYNC = "RESYNC";
	// host -> guest: the whole map (seq, map)
	public static final String SNAPSHOT = "SNAPSHOT";
	// any: leaving / host ending the session
	public static final String BYE = "BYE";

	public final String type;
	private final Map<String, String> mFields = new LinkedHashMap<>();

	public LanMessage(String type) {
		this.type = type;
	}

	public LanMessage put(String name, Object value) {
		mFields.put(name, value == null ? "" : value.toString());
		return this;
	}

	public String get(String name) {
		String v = mFields.get(name);
		return v == null ? "" : v;
	}

	public long getLong(String name) {
		try {
			return Long.parseLong(get(name));
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	public byte[] encode() throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(bytes);
		writeString(out, type);
		out.writeInt(mFields.size());
		for (Map.Entry<String, String> e : mFields.entrySet()) {
			writeString(out, e.getKey());
			writeString(out, e.getValue());
		}
		out.flush();
		return bytes.toByteArray();
	}

	public static LanMessage decode(byte[] data) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		LanMessage m = new LanMessage(readString(in));
		int count = in.readInt();
		if (count < 0 || count > 1000) {
			throw new IOException("bad message");
		}
		for (int i = 0; i < count; i++) {
			m.mFields.put(readString(in), readString(in));
		}
		return m;
	}

	private static void writeString(DataOutputStream out, String s)
			throws IOException {
		byte[] b = s.getBytes(StandardCharsets.UTF_8);
		out.writeInt(b.length);
		out.write(b);
	}

	private static String readString(DataInputStream in) throws IOException {
		int length = in.readInt();
		if (length < 0 || length > LanConnection.MAX_FRAME) {
			throw new IOException("bad message");
		}
		byte[] b = new byte[length];
		in.readFully(b);
		return new String(b, StandardCharsets.UTF_8);
	}

	public String toString() {
		return type;
	}
}
