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

import java.util.UUID;

/**
 * The unique id of this running FreeBranch: a random UUID made when the
 * program starts (a new one each start). Collaboration uses it to tell the
 * participants of a shared map apart, also two FreeBranchs on one computer.
 */
public final class InstanceId {

	private static final String ID = UUID.randomUUID().toString();

	private InstanceId() {
	}

	public static String get() {
		return ID;
	}
}
