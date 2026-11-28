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

package freebranch.controller;

import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import javax.swing.JTextField;
import javax.swing.KeyStroke;

/**
 * Text field for use in the main window. FreeBranch binds plain keys
 * window-wide (e.g. F/E/S/D move the selection, Delete removes nodes); keys
 * without Ctrl/Alt/Meta that the field itself does not use are kept from
 * reaching those bindings while typing here. Ctrl shortcuts still work.
 */
public class ShortcutSafeTextField extends JTextField {

	private static final int COMMAND_MODIFIERS = InputEvent.CTRL_DOWN_MASK
			| InputEvent.ALT_DOWN_MASK | InputEvent.META_DOWN_MASK;

	protected boolean processKeyBinding(KeyStroke ks, KeyEvent e,
			int condition, boolean pressed) {
		boolean handled = super.processKeyBinding(ks, e, condition, pressed);
		if (!handled && condition == WHEN_FOCUSED
				&& (e.getModifiersEx() & COMMAND_MODIFIERS) == 0) {
			return true;
		}
		return handled;
	}
}
