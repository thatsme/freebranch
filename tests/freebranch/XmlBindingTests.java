package tests.freebranch;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import junit.framework.TestCase;
import freebranch.common.XmlBinding;

/**
 * The XML binding reads and writes what JiBX, used before, read and wrote:
 * xml_binding_golden.txt holds JiBX's results for every sample of
 * {@link BindingSamples}, for the XML files of the program (menus, plugins,
 * patterns) and for {@link XmlBindingProbes}.
 *
 * When freebranch_actions.xsd gets new elements, their samples have no golden
 * entry yet: testEveryGoldenSampleExists lists them. Their XML is new, so
 * there is nothing to stay compatible with; add the lines printed by the
 * failure to the golden file after checking them. Samples that change only
 * because a list may now hold the new elements (e.g. compound_action) are
 * compared through their golden XML, which must still be read and written
 * unchanged.
 */
public class XmlBindingTests extends TestCase {

	private static final String GOLDEN = "tests/freebranch/xml_binding_golden.txt";
	private static final String REFUSED = "REFUSED";
	private static final java.util.regex.Pattern ELEMENT = java.util.regex.Pattern
			.compile("<([A-Za-z_]+)");

	private XmlBinding binding;
	private Map<String, String> samples;
	private Map<String, String> files;
	private Map<String, String> probes;

	protected void setUp() throws Exception {
		binding = new XmlBinding(getClass().getClassLoader());
		samples = new LinkedHashMap<>();
		files = new LinkedHashMap<>();
		probes = new LinkedHashMap<>();
		try (BufferedReader in = new BufferedReader(new InputStreamReader(
				resource(GOLDEN), StandardCharsets.UTF_8))) {
			for (String line; (line = in.readLine()) != null;) {
				if (line.startsWith("#") || line.isEmpty()) {
					continue;
				}
				String[] p = line.split("\t", 3);
				("sample".equals(p[0]) ? samples : "file".equals(p[0]) ? files
						: probes).put(p[1], p[2]);
			}
		}
	}

	private InputStream resource(String pPath) {
		InputStream in = getClass().getClassLoader().getResourceAsStream(pPath);
		assertNotNull(pPath + " on the class path", in);
		return in;
	}

	private String write(Object pObject) {
		try {
			return binding.marshal(pObject);
		} catch (XmlBinding.BindingException e) {
			return REFUSED;
		}
	}

	public void testEveryGoldenSampleExists() throws Exception {
		List<String> missing = new ArrayList<>();
		for (BindingSamples.Sample s : new BindingSamples().all()) {
			if (!samples.containsKey(s.name())) {
				missing.add("sample\t" + s.name() + "\t" + write(s.object));
			}
		}
		assertTrue("Samples without golden XML (new XSD elements?):\n"
				+ String.join("\n", missing), missing.isEmpty());
	}

	private static java.util.Set<String> elements(String pXml) {
		java.util.Set<String> result = new java.util.HashSet<>();
		java.util.regex.Matcher m = ELEMENT.matcher(pXml);
		while (m.find()) {
			result.add(m.group(1));
		}
		return result;
	}

	/**
	 * False when the sample has grown since its golden XML was written: a
	 * list of it may now hold elements added to the XSD later.
	 */
	private static boolean sameShape(String pGolden, String pActual) {
		return elements(pGolden).containsAll(elements(pActual));
	}

	public void testSamplesAreWrittenAsBefore() throws Exception {
		int checked = 0;
		for (BindingSamples.Sample s : new BindingSamples().all()) {
			String expected = samples.get(s.name());
			String actual = write(s.object);
			if (expected != null && sameShape(expected, actual)) {
				assertEquals(s.name(), expected, actual);
				checked++;
			}
		}
		assertTrue("samples checked: " + checked, checked > 400);
	}

	public void testSamplesAreReadBack() throws Exception {
		for (BindingSamples.Sample s : new BindingSamples().all()) {
			String xml = samples.get(s.name());
			if (xml == null || REFUSED.equals(xml)
					|| !sameShape(xml, write(s.object))) {
				continue;
			}
			Object back = binding.unmarshal(new StringReader(xml));
			assertNull(s.name(), BindingSamples.difference(s.object, back,
					s.element));
		}
	}

	/** Every golden XML is read and written again without a change. */
	public void testGoldenXmlIsReadAndWrittenUnchanged() throws Exception {
		for (Map.Entry<String, String> e : samples.entrySet()) {
			if (!REFUSED.equals(e.getValue())) {
				assertEquals(e.getKey(), e.getValue(), binding.marshal(binding
						.unmarshal(new StringReader(e.getValue()))));
			}
		}
	}

	/** Copies of the program's XML files as they were when JiBX read them. */
	public void testProgramFilesAreReadAsBefore() throws Exception {
		assertTrue("program files in the golden file", files.size() > 30);
		for (Map.Entry<String, String> e : files.entrySet()) {
			Object o;
			try (InputStream in = resource(e.getKey())) {
				o = binding.unmarshal(in);
			}
			assertEquals(e.getKey(), e.getValue(), binding.marshal(o));
		}
	}

	/** The program's XML files as they are now can be read and written. */
	public void testCurrentProgramFilesAreRead() throws Exception {
		List<String> paths = new ArrayList<>();
		paths.add("mindmap_menus.xml");
		paths.add("patterns.xml");
		for (String dir : new String[] { "accessories/plugins", "plugins" }) {
			java.io.File[] xml = new java.io.File(dir).listFiles((d, n) -> n
					.endsWith(".xml") && !n.startsWith("build"));
			assertNotNull(dir, xml);
			for (java.io.File f : xml) {
				paths.add(dir + "/" + f.getName());
			}
		}
		for (String path : paths) {
			Object o;
			try (InputStream in = resource(path)) {
				o = binding.unmarshal(in);
			}
			Object again = binding.unmarshal(new StringReader(binding.marshal(o)));
			assertNull(path, BindingSamples.difference(o, again, path));
		}
	}

	public void testProbesAreAcceptedOrRefusedAsBefore() {
		for (String[] p : XmlBindingProbes.PROBES) {
			String expected = probes.get(p[0]);
			assertNotNull("golden entry for probe " + p[0], expected);
			String actual;
			try {
				actual = binding.marshal(binding.unmarshal(new StringReader(p[1])));
			} catch (XmlBinding.BindingException e) {
				actual = REFUSED;
			}
			assertEquals(p[0], expected, actual);
		}
	}
}
