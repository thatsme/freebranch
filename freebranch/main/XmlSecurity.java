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

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.Source;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.sax.SAXSource;
import javax.xml.transform.stream.StreamSource;

import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

/**
 * XML parsers and XSLT transformers for XML that may come from other people
 * (a downloaded or shared map, an OPML file). Nothing outside the document
 * itself is read: no DTDs, no external entities, no other files or web
 * addresses, so a document can neither read a local file nor reveal over
 * the network that it was opened.
 */
public final class XmlSecurity {

	private static final String DISALLOW_DOCTYPE = "http://apache.org/xml/features/disallow-doctype-decl";
	private static final String LOAD_EXTERNAL_DTD = "http://apache.org/xml/features/nonvalidating/load-external-dtd";
	private static final String EXTERNAL_GENERAL = "http://xml.org/sax/features/external-general-entities";
	private static final String EXTERNAL_PARAMETER = "http://xml.org/sax/features/external-parameter-entities";

	private XmlSecurity() {
	}

	/**
	 * The XSLT engine of the Java runtime with secure processing on: the
	 * stylesheet and the document may not load anything (DTDs, imported
	 * stylesheets, document()), and Java extension functions are off.
	 */
	public static TransformerFactory transformerFactory() {
		return transformerFactory(false);
	}

	/**
	 * As transformerFactory(), but with pLocalIncludes a stylesheet may
	 * xsl:include or xsl:import local files (the user's own report
	 * stylesheets); web addresses stay blocked.
	 */
	public static TransformerFactory transformerFactory(boolean pLocalIncludes) {
		// the Java runtime's own engine, whatever else is on the class path
		TransformerFactory f = TransformerFactory.newDefaultInstance();
		try {
			f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
		} catch (javax.xml.transform.TransformerConfigurationException e) {
			throw new IllegalStateException(e);
		}
		f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
		f.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET,
				pLocalIncludes ? "file,jar:file" : "");
		return f;
	}

	/**
	 * A reader of the document to transform. With pAllowDoctype false a
	 * document with a DOCTYPE is refused (maps never have one); with true the
	 * DOCTYPE is accepted but nothing it names is loaded (OPML files written
	 * by other programs sometimes carry one).
	 */
	public static XMLReader reader(boolean pAllowDoctype) {
		try {
			SAXParserFactory f = SAXParserFactory.newInstance();
			f.setNamespaceAware(true);
			f.setValidating(false);
			f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			f.setFeature(DISALLOW_DOCTYPE, !pAllowDoctype);
			f.setFeature(LOAD_EXTERNAL_DTD, false);
			f.setFeature(EXTERNAL_GENERAL, false);
			f.setFeature(EXTERNAL_PARAMETER, false);
			f.setXIncludeAware(false);
			XMLReader reader = f.newSAXParser().getXMLReader();
			reader.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
			reader.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
			return reader;
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	/** The document to transform, read by a reader that refuses a DOCTYPE. */
	public static Source input(Source pSource) {
		return input(pSource, false);
	}

	/** The document to transform, read by reader(pAllowDoctype). */
	public static Source input(Source pSource, boolean pAllowDoctype) {
		if (pSource instanceof StreamSource) {
			StreamSource s = (StreamSource) pSource;
			InputSource in = new InputSource();
			in.setByteStream(s.getInputStream());
			in.setCharacterStream(s.getReader());
			in.setSystemId(s.getSystemId());
			in.setPublicId(s.getPublicId());
			return new SAXSource(reader(pAllowDoctype), in);
		}
		return pSource;
	}

	/** A DOM parser that refuses a DOCTYPE and loads nothing external. */
	public static DocumentBuilderFactory documentBuilderFactory() {
		DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
		try {
			f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
			f.setFeature(DISALLOW_DOCTYPE, true);
			f.setFeature(LOAD_EXTERNAL_DTD, false);
			f.setFeature(EXTERNAL_GENERAL, false);
			f.setFeature(EXTERNAL_PARAMETER, false);
		} catch (ParserConfigurationException e) {
			throw new IllegalStateException(e);
		}
		f.setXIncludeAware(false);
		f.setExpandEntityReferences(false);
		f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
		f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
		return f;
	}
}
