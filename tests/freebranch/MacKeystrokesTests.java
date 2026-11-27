package tests.freebranch;

import java.util.Properties;

import junit.framework.TestCase;
import freebranch.main.MacKeystrokes;

/** macOS shortcuts: Command instead of Control, except where macOS needs it. */
public class MacKeystrokesTests extends TestCase {

	public void testControlBecomesCommand() {
		assertEquals("meta Z", MacKeystrokes.toMac("keystroke_undo", "control Z"));
		assertEquals("meta shift P", MacKeystrokes.toMac("keystroke_command_palette", "control shift P"));
		assertEquals("meta alt V", MacKeystrokes.toMac("keystroke_x", "control alt V"));
		assertEquals("meta COMMA", MacKeystrokes.toMac("keystroke_option_dialog", "control COMMA"));
	}

	public void testRedoIsCommandShiftZ() {
		assertEquals("meta shift Z", MacKeystrokes.toMac("keystroke_redo", "control Y"));
	}

	public void testCombinationsOfMacOsStayControl() {
		assertEquals("control Q", MacKeystrokes.toMac("keystroke_jump", "control Q"));
		assertEquals("control H", MacKeystrokes.toMac("keystroke_export", "control H"));
		assertEquals("control SPACE", MacKeystrokes.toMac("keystroke_fold", "control SPACE"));
		assertEquals("control alt M", MacKeystrokes.toMac("keystroke_map", "control alt M"));
		assertEquals("control F5", MacKeystrokes.toMac("keystroke_pattern", "control F5"));
	}

	public void testOtherShortcutsUnchanged() {
		assertEquals("alt ENTER", MacKeystrokes.toMac("keystroke_edit_long_node", "alt ENTER"));
		assertEquals("F2", MacKeystrokes.toMac("keystroke_edit", "F2"));
		assertEquals("INSERT", MacKeystrokes.toMac("keystroke_add_child", "INSERT"));
	}

	public void testOnlyShortcutPropertiesChange() {
		Properties p = new Properties();
		p.setProperty("keystroke_copy", "control C");
		p.setProperty("some_text", "control C");
		MacKeystrokes.apply(p);
		assertEquals("meta C", p.getProperty("keystroke_copy"));
		assertEquals("control C", p.getProperty("some_text"));
	}

	/** The user's own setting is kept: it overrides the changed default. */
	public void testUserSettingsWin() {
		Properties defaults = new Properties();
		defaults.setProperty("keystroke_copy", "control C");
		Properties user = new Properties(defaults);
		user.setProperty("keystroke_copy", "control shift C");
		MacKeystrokes.apply(defaults);
		assertEquals("control shift C", user.getProperty("keystroke_copy"));
		user.remove("keystroke_copy");
		assertEquals("meta C", user.getProperty("keystroke_copy"));
	}
}
