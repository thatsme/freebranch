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
package freebranch.common;

import java.io.InputStream;
import java.io.Reader;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.stream.Location;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import de.foltin.StringEncoder;

/**
 * Reads and writes the classes generated from freebranch_actions.xsd (undo
 * actions, patterns, menus, plugin descriptions, stored window state, ...)
 * as XML, following the binding.xml that the generator (de.foltin.
 * CompileXsdStart) writes next to the classes.
 *
 * <p>
 * The XML is the one JiBX, used before, read and wrote, so that stored
 * preferences, pattern files and the actions exchanged in shared maps stay
 * compatible: attributes before child elements, optional numbers and
 * booleans left out when 0 or false, strings encoded with
 * {@link StringEncoder}, elements read in the binding's order (lists marked
 * unordered in any order, lists without item types take any mapped
 * element), unknown attributes ignored, unknown elements refused.
 */
public final class XmlBinding {

	public static final String BINDING_RESOURCE = "freebranch/controller/actions/generated/instance/binding.xml";

	private static final String DECLARATION = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";

	/** The XML does not match the binding, or an object cannot be written. */
	public static final class BindingException extends Exception {
		private static final long serialVersionUID = 1L;

		BindingException(String pMessage) {
			super(pMessage);
		}

		BindingException(String pMessage, Throwable pCause) {
			super(pMessage, pCause);
		}
	}

	private enum Kind {
		ATTRIBUTE, ELEMENT_VALUE, TEXT, STRUCTURE, COLLECTION
	}

	/** One entry of a class's mapping. */
	private static final class Item {
		final Kind kind;
		/** XML name (attribute or element value), null otherwise */
		final String name;
		final String fieldName;
		final boolean required;
		/** STRUCTURE: the class; COLLECTION: the item classes */
		final List<String> classes;
		Field field;

		Item(Kind pKind, String pName, String pField, boolean pRequired,
				List<String> pClasses) {
			kind = pKind;
			name = pName;
			fieldName = pField;
			required = pRequired;
			classes = pClasses;
		}
	}

	/** The mapping of a class: its element and its items. */
	private static final class Mapping {
		final String element;
		final Class<?> type;
		final List<Item> attributes = new ArrayList<>();
		final List<Item> content = new ArrayList<>();

		Mapping(String pElement, Class<?> pType) {
			element = pElement;
			type = pType;
		}
	}

	private final Map<String, Mapping> mByElement = new HashMap<>();
	private final Map<Class<?>, Mapping> mByClass = new HashMap<>();
	private final XMLInputFactory mInputFactory;

	/** Reads binding.xml with the class loader of the generated classes. */
	public XmlBinding(ClassLoader pLoader) throws BindingException {
		try (InputStream in = pLoader.getResourceAsStream(BINDING_RESOURCE)) {
			if (in == null) {
				throw new BindingException(BINDING_RESOURCE + " not found");
			}
			load(freebranch.main.XmlSecurity.documentBuilderFactory()
					.newDocumentBuilder()
					.parse(in), pLoader);
		} catch (BindingException e) {
			throw e;
		} catch (Exception e) {
			throw new BindingException("Cannot read " + BINDING_RESOURCE, e);
		}
		mInputFactory = XMLInputFactory.newFactory();
		// no DTDs, no external entities: the XML can come from the network
		mInputFactory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
		mInputFactory.setProperty(
				XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
		mInputFactory.setProperty(XMLInputFactory.IS_COALESCING, true);
	}

	// ------------------------------------------------------------ binding

	private void load(Document pBinding, ClassLoader pLoader)
			throws ReflectiveOperationException, BindingException {
		Map<String, Element> types = new HashMap<>();
		Map<String, Element> typeOfClass = new HashMap<>();
		Map<String, String> elementOfClass = new LinkedHashMap<>();
		for (Element m : children(pBinding.getDocumentElement(), "mapping")) {
			if (m.hasAttribute("type-name")) {
				types.put(m.getAttribute("type-name"), m);
				typeOfClass.put(m.getAttribute("class"), m);
			} else {
				elementOfClass.put(m.getAttribute("class"), m.getAttribute("name"));
			}
		}
		for (Map.Entry<String, String> e : elementOfClass.entrySet()) {
			Mapping mapping = new Mapping(e.getValue(), Class.forName(e.getKey(),
					false, pLoader));
			Element type = typeOfClass.get(e.getKey());
			if (type == null) {
				throw new BindingException("No type mapping for " + e.getKey());
			}
			addItems(mapping, type, types);
			for (Item item : mapping.attributes) {
				item.field = field(mapping.type, item.fieldName);
			}
			for (Item item : mapping.content) {
				item.field = field(mapping.type, item.fieldName);
			}
			mByElement.put(mapping.element, mapping);
			mByClass.put(mapping.type, mapping);
		}
		// structures and collections name classes: check they are mapped
		for (Mapping m : mByClass.values()) {
			for (Item item : m.content) {
				if (item.classes != null) {
					for (String c : item.classes) {
						if (!elementOfClass.containsKey(c)) {
							throw new BindingException("No mapping for " + c);
						}
					}
				}
			}
		}
		for (Mapping m : mByClass.values()) {
			for (Item item : m.content) {
				if (item.classes != null) {
					List<String> elements = new ArrayList<>();
					for (String c : item.classes) {
						elements.add(elementOfClass.get(c));
					}
					item.classes.clear();
					item.classes.addAll(elements);
				}
			}
		}
	}

	/** Adds the items of a type mapping (base types first, in place). */
	private void addItems(Mapping pMapping, Element pType,
			Map<String, Element> pTypes) throws BindingException {
		for (Node n = pType.getFirstChild(); n != null; n = n.getNextSibling()) {
			if (!(n instanceof Element)) {
				continue;
			}
			Element e = (Element) n;
			String tag = e.getTagName();
			String usage = e.getAttribute("usage");
			if ("structure".equals(tag) && !e.hasAttribute("field")) {
				Element base = pTypes.get(e.getAttribute("map-as"));
				if (base == null) {
					throw new BindingException("Unknown type "
							+ e.getAttribute("map-as"));
				}
				addItems(pMapping, base, pTypes);
			} else if ("structure".equals(tag)) {
				List<String> c = new ArrayList<>();
				c.add(e.getAttribute("map-as"));
				pMapping.content.add(new Item(Kind.STRUCTURE, null, e
						.getAttribute("field"), "required".equals(usage), c));
			} else if ("collection".equals(tag)) {
				List<String> c = new ArrayList<>();
				for (Element s : children(e, "structure")) {
					c.add(s.getAttribute("map-as"));
				}
				pMapping.content.add(new Item(Kind.COLLECTION, null, e
						.getAttribute("field"), false, c));
			} else if ("value".equals(tag)) {
				String style = e.getAttribute("style");
				// JiBX: a value is required unless declared optional
				boolean required = !"optional".equals(usage);
				if ("attribute".equals(style)) {
					pMapping.attributes.add(new Item(Kind.ATTRIBUTE, e
							.getAttribute("name"), e.getAttribute("field"),
							required, null));
				} else if ("text".equals(style)) {
					pMapping.content.add(new Item(Kind.TEXT, null, e
							.getAttribute("field"), required, null));
				} else {
					pMapping.content.add(new Item(Kind.ELEMENT_VALUE, e
							.getAttribute("name"), e.getAttribute("field"),
							required, null));
				}
			} else {
				throw new BindingException("Unsupported binding element <" + tag
						+ ">");
			}
		}
	}

	private static Field field(Class<?> pClass, String pName)
			throws NoSuchFieldException {
		for (Class<?> c = pClass; c != null; c = c.getSuperclass()) {
			try {
				Field f = c.getDeclaredField(pName);
				f.setAccessible(true);
				return f;
			} catch (NoSuchFieldException e) {
				// look in the superclass
			}
		}
		throw new NoSuchFieldException(pClass.getName() + "." + pName);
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

	// ------------------------------------------------------------ writing

	/** The XML document of an object of a generated class. */
	public String marshal(Object pObject) throws BindingException {
		StringBuilder out = new StringBuilder(DECLARATION);
		write(out, pObject);
		return out.toString();
	}

	private void write(StringBuilder pOut, Object pObject)
			throws BindingException {
		Mapping m = mByClass.get(pObject.getClass());
		if (m == null) {
			throw new BindingException("No mapping for class "
					+ pObject.getClass().getName());
		}
		pOut.append('<').append(m.element);
		for (Item a : m.attributes) {
			String value = format(a, get(a, pObject), pObject);
			if (value != null) {
				pOut.append(' ').append(a.name).append("=\"");
				escape(pOut, value, true);
				pOut.append('"');
			}
		}
		StringBuilder content = new StringBuilder();
		boolean hasContent = false;
		for (Item item : m.content) {
			hasContent |= writeContent(content, item, get(item, pObject), pObject);
		}
		if (hasContent) {
			pOut.append('>').append(content).append("</").append(m.element)
					.append('>');
		} else {
			pOut.append("/>");
		}
	}

	/** Writes one content item; true when something was written. */
	private boolean writeContent(StringBuilder pOut, Item pItem, Object pValue,
			Object pOwner) throws BindingException {
		switch (pItem.kind) {
		case ELEMENT_VALUE: {
			String value = format(pItem, pValue, pOwner);
			if (value == null) {
				return false;
			}
			pOut.append('<').append(pItem.name);
			if (value.isEmpty()) {
				pOut.append("/>");
			} else {
				pOut.append('>');
				escape(pOut, value, false);
				pOut.append("</").append(pItem.name).append('>');
			}
			return true;
		}
		case TEXT: {
			String value = format(pItem, pValue, pOwner);
			if (value != null) {
				escape(pOut, value, false);
			}
			// an element with text content is never written empty (<x/>)
			return true;
		}
		case STRUCTURE:
			if (pValue == null) {
				if (pItem.required) {
					throw nullValue("element", pItem.fieldName, pOwner);
				}
				return false;
			}
			write(pOut, pValue);
			return true;
		case COLLECTION: {
			List<?> list = (List<?>) pValue;
			if (list == null || list.isEmpty()) {
				return false;
			}
			for (Object o : list) {
				write(pOut, o);
			}
			return true;
		}
		default:
			throw new IllegalStateException(pItem.kind.toString());
		}
	}

	/** The text of a value, or null when it is left out. */
	private static String format(Item pItem, Object pValue, Object pOwner)
			throws BindingException {
		if (pValue == null) {
			if (pItem.required) {
				throw nullValue(pItem.kind == Kind.ATTRIBUTE ? "attribute"
						: "element", pItem.name != null ? pItem.name
						: pItem.fieldName, pOwner);
			}
			return null;
		}
		if (pValue instanceof String) {
			return StringEncoder.encode((String) pValue);
		}
		if (!pItem.required && isDefault(pValue)) {
			return null;
		}
		if (pValue instanceof Double) {
			return formatDouble((Double) pValue);
		}
		if (pValue instanceof Float) {
			float f = (Float) pValue;
			return Float.isInfinite(f) ? formatDouble(f) : Float.toString(f);
		}
		return pValue.toString();
	}

	private static boolean isDefault(Object pValue) {
		if (pValue instanceof Boolean) {
			return !((Boolean) pValue);
		}
		if (pValue instanceof Number) {
			// 0 and -0.0 count as not set
			return ((Number) pValue).doubleValue() == 0;
		}
		return false;
	}

	private static String formatDouble(double pValue) {
		if (pValue == Double.POSITIVE_INFINITY) {
			return "INF";
		}
		if (pValue == Double.NEGATIVE_INFINITY) {
			return "-INF";
		}
		return Double.toString(pValue);
	}

	private static BindingException nullValue(String pWhat, String pName,
			Object pOwner) {
		return new BindingException("null value for " + pWhat + " \"" + pName
				+ "\" from object of type " + pOwner.getClass().getName());
	}

	/**
	 * Escapes as JiBX did: &amp; and &lt; always, &quot; in attributes, &gt;
	 * only after "]]".
	 */
	private static void escape(StringBuilder pOut, String pText,
			boolean pAttribute) {
		for (int i = 0; i < pText.length(); i++) {
			char c = pText.charAt(i);
			if (c == '&') {
				pOut.append("&amp;");
			} else if (c == '<') {
				pOut.append("&lt;");
			} else if (c == '"' && pAttribute) {
				pOut.append("&quot;");
			} else if (c == '>' && i >= 2 && pText.charAt(i - 1) == ']'
					&& pText.charAt(i - 2) == ']') {
				pOut.append("&gt;");
			} else {
				pOut.append(c);
			}
		}
	}

	private static Object get(Item pItem, Object pObject) {
		try {
			return pItem.field.get(pObject);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	// ------------------------------------------------------------ reading

	/** Reads an XML document (from a string or file reader). */
	public Object unmarshal(Reader pReader) throws BindingException {
		try {
			return read(mInputFactory.createXMLStreamReader(pReader));
		} catch (XMLStreamException e) {
			throw new BindingException(e.getMessage(), e);
		}
	}

	/** Reads an XML document; the encoding comes from its declaration. */
	public Object unmarshal(InputStream pStream) throws BindingException {
		try {
			return read(mInputFactory.createXMLStreamReader(pStream));
		} catch (XMLStreamException e) {
			throw new BindingException(e.getMessage(), e);
		}
	}

	private Object read(XMLStreamReader pXml) throws XMLStreamException,
			BindingException {
		try {
			while (pXml.getEventType() != XMLStreamConstants.START_ELEMENT) {
				if (!pXml.hasNext()) {
					throw new BindingException("No element in the document");
				}
				pXml.next();
			}
			return readElement(pXml);
		} finally {
			pXml.close();
		}
	}

	/** Reads the element at the reader's start tag, up to its end tag. */
	private Object readElement(XMLStreamReader pXml) throws XMLStreamException,
			BindingException {
		String name = pXml.getLocalName();
		Mapping m = mByElement.get(name);
		if (m == null) {
			throw error(pXml, "No mapping for element \"" + name + "\"");
		}
		Object o;
		try {
			o = m.type.getDeclaredConstructor().newInstance();
		} catch (ReflectiveOperationException e) {
			throw new BindingException("Cannot create " + m.type.getName(), e);
		}
		for (Item a : m.attributes) {
			String value = attribute(pXml, a.name);
			if (value == null) {
				if (a.required) {
					throw error(pXml, "Missing required attribute \"" + a.name
							+ "\"");
				}
			} else {
				set(pXml, a, o, value);
			}
		}
		if (!m.content.isEmpty() && m.content.get(0).kind == Kind.TEXT) {
			set(pXml, m.content.get(0), o, readText(pXml));
			return o;
		}
		String next = nextChild(pXml);
		for (Item item : m.content) {
			next = readContent(pXml, item, o, next);
		}
		if (next != null) {
			throw error(pXml, "Unexpected element \"" + next + "\" in \"" + name
					+ "\"");
		}
		return o;
	}

	/**
	 * Reads the child elements of one item, starting with the child pNext
	 * (null: end of the parent); returns the next unread child.
	 */
	private String readContent(XMLStreamReader pXml, Item pItem, Object pOwner,
			String pNext) throws XMLStreamException, BindingException {
		switch (pItem.kind) {
		case ELEMENT_VALUE:
			if (pItem.name.equals(pNext)) {
				set(pXml, pItem, pOwner, readText(pXml));
				return nextChild(pXml);
			}
			if (pItem.required) {
				throw expected(pXml, pItem.name, pNext);
			}
			return pNext;
		case STRUCTURE:
			if (pItem.classes.get(0).equals(pNext)) {
				setField(pItem, pOwner, readElement(pXml));
				return nextChild(pXml);
			}
			if (pItem.required) {
				throw expected(pXml, pItem.classes.get(0), pNext);
			}
			return pNext;
		case COLLECTION: {
			List<Object> list = new ArrayList<>();
			Set<String> names = new LinkedHashSet<>(pItem.classes);
			String next = pNext;
			// JiBX: a collection without item types takes any mapped element
			while (next != null && (names.isEmpty() ? mByElement
					.containsKey(next) : names.contains(next))) {
				list.add(readElement(pXml));
				next = nextChild(pXml);
			}
			setField(pItem, pOwner, list);
			return next;
		}
		default:
			throw error(pXml, "Text content not expected here");
		}
	}

	/** The value of an attribute without namespace, or null. */
	private static String attribute(XMLStreamReader pXml, String pName) {
		for (int i = 0; i < pXml.getAttributeCount(); i++) {
			String ns = pXml.getAttributeNamespace(i);
			if ((ns == null || ns.isEmpty())
					&& pName.equals(pXml.getAttributeLocalName(i))) {
				return pXml.getAttributeValue(i);
			}
		}
		return null;
	}

	/**
	 * Moves to the next child start tag of the current element and returns
	 * its name, or null at the element's end tag.
	 */
	private static String nextChild(XMLStreamReader pXml)
			throws XMLStreamException {
		while (pXml.hasNext()) {
			int event = pXml.next();
			if (event == XMLStreamConstants.START_ELEMENT) {
				return pXml.getLocalName();
			}
			if (event == XMLStreamConstants.END_ELEMENT) {
				return null;
			}
		}
		return null;
	}

	/** The text of the current element, which must not have children. */
	private static String readText(XMLStreamReader pXml)
			throws XMLStreamException, BindingException {
		String name = pXml.getLocalName();
		StringBuilder text = new StringBuilder();
		while (pXml.hasNext()) {
			int event = pXml.next();
			switch (event) {
			case XMLStreamConstants.CHARACTERS:
			case XMLStreamConstants.CDATA:
			case XMLStreamConstants.SPACE:
				text.append(pXml.getText());
				break;
			case XMLStreamConstants.START_ELEMENT:
				throw error(pXml, "Element \"" + pXml.getLocalName()
						+ "\" not expected in \"" + name + "\"");
			case XMLStreamConstants.END_ELEMENT:
				return text.toString();
			default:
				// comments, processing instructions
			}
		}
		throw error(pXml, "Unexpected end of document in \"" + name + "\"");
	}

	private static void set(XMLStreamReader pXml, Item pItem, Object pOwner,
			String pText) throws BindingException {
		Class<?> type = pItem.field.getType();
		String name = pItem.name != null ? pItem.name : pItem.fieldName;
		try {
			setField(pItem, pOwner, parse(type, pText));
		} catch (IllegalArgumentException e) {
			throw error(pXml, "Invalid value '" + pText + "' for \"" + name
					+ "\": " + e.getMessage());
		}
	}

	private static Object parse(Class<?> pType, String pText) {
		if (pType == String.class) {
			return StringEncoder.decode(pText);
		}
		String t = pText.trim();
		if (pType == int.class) {
			return Integer.parseInt(t);
		}
		if (pType == long.class) {
			return Long.parseLong(t);
		}
		if (pType == boolean.class) {
			if ("true".equals(t) || "1".equals(t)) {
				return Boolean.TRUE;
			}
			if ("false".equals(t) || "0".equals(t)) {
				return Boolean.FALSE;
			}
			throw new IllegalArgumentException("not a boolean");
		}
		if (pType == double.class) {
			return parseDouble(t);
		}
		if (pType == float.class) {
			return (float) parseDouble(t);
		}
		throw new IllegalArgumentException("unsupported type " + pType);
	}

	private static double parseDouble(String pText) {
		if ("INF".equals(pText)) {
			return Double.POSITIVE_INFINITY;
		}
		if ("-INF".equals(pText)) {
			return Double.NEGATIVE_INFINITY;
		}
		return Double.parseDouble(pText);
	}

	private static void setField(Item pItem, Object pOwner, Object pValue) {
		try {
			pItem.field.set(pOwner, pValue);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static BindingException expected(XMLStreamReader pXml,
			String pElement, String pFound) {
		return error(pXml, "Expected \"" + pElement + "\" start tag, found "
				+ (pFound == null ? "end tag" : "\"" + pFound + "\" start tag"));
	}

	private static BindingException error(XMLStreamReader pXml, String pMessage) {
		Location l = pXml.getLocation();
		return new BindingException(pMessage
				+ (l == null ? "" : " (line " + l.getLineNumber() + ", col "
						+ l.getColumnNumber() + ")"));
	}
}
