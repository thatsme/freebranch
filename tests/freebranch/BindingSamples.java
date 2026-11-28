package tests.freebranch;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Sample objects of every class of the XML binding
 * (freebranch_actions.xsd -> binding.xml), filled from the binding itself so
 * that new XSD elements get samples without changes here. The values are
 * deterministic: the same sample is built on every run.
 *
 * Variants: "full" (every field set), "zero" (primitives 0/false, objects,
 * strings and lists empty), "special" (characters that need escaping or
 * encoding, unusual numbers), "empty" (strings set to "").
 */
public final class BindingSamples {

	public static final String BINDING = "freebranch/controller/actions/generated/instance/binding.xml";
	public static final String[] VARIANTS = { "full", "zero", "special", "empty" };

	/** A sample: root element name, variant and the object. */
	public static final class Sample {
		public final String element;
		public final String variant;
		public final Object object;

		Sample(String pElement, String pVariant, Object pObject) {
			element = pElement;
			variant = pVariant;
			object = pObject;
		}

		public String name() {
			return element + "." + variant;
		}
	}

	/** class name -> abstract type mapping (fields of the class) */
	private final Map<String, Element> typeByName = new LinkedHashMap<>();
	/** class name -> element name of its concrete mapping */
	private final Map<String, String> elementOfClass = new LinkedHashMap<>();
	private final Map<String, Element> typeOfClass = new LinkedHashMap<>();

	public BindingSamples() throws Exception {
		Document doc;
		try (InputStream in = getClass().getClassLoader().getResourceAsStream(
				BINDING)) {
			if (in == null) {
				throw new IllegalStateException(BINDING + " not on the class path");
			}
			doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
					.parse(in);
		}
		for (Element m : children(doc.getDocumentElement(), "mapping")) {
			if (m.hasAttribute("type-name")) {
				typeByName.put(m.getAttribute("type-name"), m);
				typeOfClass.put(m.getAttribute("class"), m);
			} else if (m.hasAttribute("name")) {
				elementOfClass.put(m.getAttribute("class"), m.getAttribute("name"));
			}
		}
	}

	/** All samples, in binding order. */
	public List<Sample> all() throws Exception {
		List<Sample> result = new ArrayList<>();
		for (Map.Entry<String, String> e : elementOfClass.entrySet()) {
			for (String variant : VARIANTS) {
				result.add(new Sample(e.getValue(), variant, create(e.getKey(),
						variant, 0)));
			}
		}
		return result;
	}

	private Object create(String pClass, String pVariant, int pDepth)
			throws Exception {
		Object o = Class.forName(pClass).getDeclaredConstructor().newInstance();
		fill(o, typeOfClass.get(pClass), pVariant, pDepth, new int[] { 0 });
		return o;
	}

	private void fill(Object pObject, Element pType, String pVariant,
			int pDepth, int[] pCounter) throws Exception {
		for (Node n = pType.getFirstChild(); n != null; n = n.getNextSibling()) {
			if (!(n instanceof Element)) {
				continue;
			}
			Element item = (Element) n;
			String tag = item.getTagName();
			if ("structure".equals(tag) && !item.hasAttribute("field")) {
				// base type: its fields belong to this object
				fill(pObject, typeByName.get(item.getAttribute("map-as")),
						pVariant, pDepth, pCounter);
			} else if ("structure".equals(tag)) {
				if (!"zero".equals(pVariant) || "required".equals(item
						.getAttribute("usage"))) {
					set(pObject, item.getAttribute("field"), create(
							item.getAttribute("map-as"), pVariant, pDepth + 1));
				}
			} else if ("value".equals(tag)) {
				Field f = field(pObject.getClass(), item.getAttribute("field"));
				f.set(pObject, value(f.getType(), pVariant, pCounter[0]++));
			} else if ("collection".equals(tag) && !"zero".equals(pVariant)
					&& pDepth < 2) {
				List<Object> list = new ArrayList<>();
				for (Element s : children(item, "structure")) {
					list.add(create(s.getAttribute("map-as"), pVariant,
							pDepth + 1));
				}
				set(pObject, item.getAttribute("field"), list);
			}
		}
	}

	/** The value of the n-th value field of an object for a variant. */
	private static Object value(Class<?> pType, String pVariant, int pN) {
		boolean zero = "zero".equals(pVariant);
		boolean special = "special".equals(pVariant);
		if (pType == String.class) {
			if (zero) {
				return null;
			}
			if ("empty".equals(pVariant)) {
				return "";
			}
			return special ? " a&b <c> \"d\" 'e' \\f é中😀\u0001\n\tg " + pN
					: "v" + pN;
		}
		if (pType == int.class) {
			return zero ? 0 : special ? -2147483647 + pN : 10 + pN;
		}
		if (pType == long.class) {
			return zero ? 0L : special ? Long.MAX_VALUE - pN : 1000L + pN;
		}
		if (pType == boolean.class) {
			return !zero && (special || pN % 2 == 0);
		}
		if (pType == double.class) {
			return zero ? 0.0 : special ? (pN % 2 == 0 ? 1.0E-7 : 12345678.125)
					: 2.0 + pN / 4.0;
		}
		if (pType == float.class) {
			return zero ? 0f : special ? 0.1f : 1.5f + pN;
		}
		throw new IllegalArgumentException("No sample value for " + pType);
	}

	private static void set(Object pObject, String pField, Object pValue)
			throws Exception {
		field(pObject.getClass(), pField).set(pObject, pValue);
	}

	static Field field(Class<?> pClass, String pName) throws NoSuchFieldException {
		for (Class<?> c = pClass; c != null; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(pName);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException e) {
				// superclass
			}
		}
		throw new NoSuchFieldException(pClass.getName() + "." + pName);
	}

	/**
	 * Compares two objects of the binding field by field (lists element by
	 * element); returns null when equal, otherwise the path of the first
	 * difference.
	 */
	public static String difference(Object pA, Object pB, String pPath)
			throws IllegalAccessException {
		if (pA == pB) {
			return null;
		}
		if (pA == null || pB == null || pA.getClass() != pB.getClass()) {
			return pPath + ": " + pA + " / " + pB;
		}
		if (pA instanceof List) {
			List<?> a = (List<?>) pA;
			List<?> b = (List<?>) pB;
			if (a.size() != b.size()) {
				return pPath + ": size " + a.size() + " / " + b.size();
			}
			for (int i = 0; i < a.size(); i++) {
				String d = difference(a.get(i), b.get(i), pPath + "[" + i + "]");
				if (d != null) {
					return d;
				}
			}
			return null;
		}
		if (pA.getClass().getName().startsWith("java.")) {
			return pA.equals(pB) ? null : pPath + ": " + pA + " / " + pB;
		}
		for (Class<?> c = pA.getClass(); c != Object.class; c = c.getSuperclass()) {
			for (Field f : c.getDeclaredFields()) {
				if (Modifier.isStatic(f.getModifiers())) {
					continue;
				}
				f.setAccessible(true);
				String d = difference(f.get(pA), f.get(pB), pPath + "." + f.getName());
				if (d != null) {
					return d;
				}
			}
		}
		return null;
	}

	private static List<Element> children(Element pParent, String pTag) {
		List<Element> result = new ArrayList<>();
		for (Node n = pParent.getFirstChild(); n != null; n = n.getNextSibling()) {
			if (n instanceof Element && pTag.equals(((Element) n).getTagName())) {
				result.add((Element) n);
			}
		}
		return result;
	}
}
