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

package tests.freebranch;

import java.awt.Rectangle;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Locale;

import javax.swing.JPanel;

import freebranch.main.FreeBranch;
import freebranch.modes.MindMap;
import freebranch.modes.attributes.AttributeRegistry;
import freebranch.modes.attributes.PropertyType;
import freebranch.modes.mindmapmode.MindMapMapModel;
import freebranch.view.mindmapview.IndependantMapViewCreator;

/** Typed node properties (attributes). */
public class PropertyTypeTests extends FreeBranchTestBase {

	private static PropertyType infer(String... values) {
		return PropertyType.infer(Arrays.asList(values).iterator());
	}

	public void testInference() {
		assertEquals(PropertyType.NUMBER, infer("12", "3.5", "", "-1"));
		assertEquals(PropertyType.DATE, infer("2026-12-03", "2027-01-31"));
		assertEquals(PropertyType.CHECKBOX, infer("true", "false", "yes"));
		assertEquals(PropertyType.LINK, infer("https://a.org", "mailto:x@y.z"));
		assertEquals(PropertyType.TEXT, infer("12", "twelve"));
		assertEquals(PropertyType.TEXT, infer());
		// 0/1 are numbers rather than yes/no
		assertEquals(PropertyType.NUMBER, infer("0", "1"));
	}

	public void testNormalizeStoresPlainValues() {
		assertEquals("1.5", PropertyType.NUMBER.normalize(" 1,5 "));
		assertEquals("1200", PropertyType.NUMBER.normalize("1200.00"));
		assertEquals("true", PropertyType.CHECKBOX.normalize("Yes"));
		assertEquals("2026-12-03", PropertyType.DATE.normalize("2026-12-03"));
	}

	public void testAccepts() {
		assertTrue(PropertyType.NUMBER.accepts("42"));
		assertFalse(PropertyType.NUMBER.accepts("forty-two"));
		assertTrue(PropertyType.DATE.accepts(""));
		assertFalse(PropertyType.DATE.accepts("3/12/2026"));
		assertTrue(PropertyType.TEXT.accepts("anything"));
	}

	public void testCompareByValueNotText() {
		assertTrue(PropertyType.NUMBER.compare("9", "10") < 0);
		assertTrue(PropertyType.TEXT.compare("9", "10") > 0);
		assertTrue(PropertyType.DATE.compare("2026-02-01", "2026-10-01") < 0);
		// empty values sort last
		assertTrue(PropertyType.NUMBER.compare("", "1") > 0);
	}

	public void testDisplay() {
		assertEquals("Dec 3, 2026",
				PropertyType.DATE.display("2026-12-03", Locale.US));
		assertEquals("✓", PropertyType.CHECKBOX.display("true", Locale.US));
		assertEquals("not a date",
				PropertyType.DATE.display("not a date", Locale.US));
	}

	public void testTypeIsSavedAndLoadedWithTheMap() throws Exception {
		File dir = new File("bin/test-property-types");
		dir.mkdirs();
		File map = new File(dir, "typed.mm");
		File saved = new File(dir, "typed-saved.mm");
		try (Writer w = new OutputStreamWriter(new FileOutputStream(map),
				"UTF-8")) {
			w.write("<map version=\"1.0.1\">"
					+ "<attribute_registry><attribute_name NAME=\"Cost\" TYPE=\"number\"/>"
					+ "<attribute_name NAME=\"Odd\" TYPE=\"no-such-type\"/></attribute_registry>"
					+ "<node TEXT=\"Root\"><attribute NAME=\"Cost\" VALUE=\"12\"/>"
					+ "<attribute NAME=\"Status\" VALUE=\"open\"/>"
					+ "<attribute NAME=\"Odd\" VALUE=\"x\"/></node></map>");
		}
		MindMap model = open(map);
		AttributeRegistry registry = model.getRegistry().getAttributes();
		assertEquals(PropertyType.NUMBER, registry.getElement("Cost")
				.getExplicitType());
		// unknown type names are ignored, not an error
		assertNull(registry.getElement("Odd").getExplicitType());
		assertNull(registry.getElement("Status").getExplicitType());

		registry.getElement("Status").setExplicitType(PropertyType.CHOICE);
		assertTrue(((MindMapMapModel) model).save(saved));
		String xml = new String(Files.readAllBytes(saved.toPath()),
				StandardCharsets.UTF_8);
		assertTrue(xml, xml.indexOf("TYPE=\"choice\"") >= 0);
		// the values themselves stay plain text
		assertTrue(xml, xml.indexOf("VALUE=\"12\"") >= 0);

		AttributeRegistry again = open(saved).getRegistry().getAttributes();
		assertEquals(PropertyType.CHOICE, again.getElement("Status")
				.getExplicitType());
		assertEquals(PropertyType.NUMBER, again.getElement("Cost").getType());
	}

	private MindMap open(File file) throws Exception {
		mFreeBranchMain.getProperties().setProperty(
				FreeBranch.RESOURCES_CONVERT_TO_CURRENT_VERSION, "true");
		JPanel parent = new JPanel();
		parent.setBounds(new Rectangle(0, 0, 400, 600));
		return new IndependantMapViewCreator().createMapViewForFile(
				file.getPath(), parent, mFreeBranchMain).getModel();
	}
}
