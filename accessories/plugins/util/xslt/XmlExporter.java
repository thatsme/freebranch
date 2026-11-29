/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2026 Joerg Mueller, Daniel Polansky, Christian Foltin, Dimitri Polivaev and others.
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
/*
 * XmlExporter.java
 *
 * Created on 27 January 2004, 17:23
 */

package accessories.plugins.util.xslt;

import java.io.File;
import java.io.FileOutputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import accessories.plugins.ExportWithXSLT;
import freebranch.modes.MindMap;
import freebranch.modes.attributes.NodeAttributeTableModel;

/**
 * Runs a user's stylesheet on a map (File > Export > Using XSLT). The
 * stylesheet gets the same input as FreeMind's own exports: the map XML
 * with each property's formatted value (DISPLAY) and type (TYPE) and the
 * totals (&lt;total&gt;), and the parameters decimal_separator and
 * grouping_separator of the user's locale. Pictures in an HTML result are
 * embedded.
 */
public class XmlExporter {

	public XmlExporter() {
	}

	/**
	 * Transforms the map with the stylesheet into resultFile.
	 *
	 * @return null when it worked, otherwise the error (with the line of
	 *         the stylesheet when known).
	 */
	public String transform(MindMap map, File xsltFile, File resultFile) {
		try {
			return transform(map, xsltFile.toURI().toURL(), resultFile);
		} catch (java.net.MalformedURLException e) {
			return e.toString();
		}
	}

	/** The message with its line, also when only the cause knows the line. */
	static String describe(TransformerException e) {
		String text = e.getMessageAndLocation();
		if (e.getLocator() == null) {
			for (Throwable c = e.getCause(); c != null; c = c.getCause()) {
				if (c instanceof org.xml.sax.SAXParseException) {
					org.xml.sax.SAXParseException p = (org.xml.sax.SAXParseException) c;
					if (p.getLineNumber() > 0) {
						return text + " (line " + p.getLineNumber() + ", column "
								+ p.getColumnNumber() + ")";
					}
				}
			}
		}
		return text;
	}

	/** The first problem that names a line, else the last (the cause). */
	static String mostUseful(java.util.List<String> problems) {
		for (String p : problems) {
			if (p.matches("(?s).*\\b[Ll]ine\\b.*")) {
				return p;
			}
		}
		return problems.get(problems.size() - 1);
	}

	/** Like transform(map, file, result) for a stylesheet at an URL. */
	public String transform(MindMap map, java.net.URL xslt, File resultFile) {
		// the problems the processor reports; the one naming a line is shown
		final java.util.List<String> problems = new java.util.ArrayList<>();
		javax.xml.transform.ErrorListener listener = new javax.xml.transform.ErrorListener() {
			public void warning(TransformerException e) {
			}

			public void error(TransformerException e)
					throws TransformerException {
				remember(e);
				throw e;
			}

			public void fatalError(TransformerException e)
					throws TransformerException {
				remember(e);
				throw e;
			}

			private void remember(TransformerException e) {
				problems.add(describe(e));
			}
		};
		try {
			StringWriter xml = new StringWriter();
			NodeAttributeTableModel.exportXml(map, xml);
			// own report stylesheets may include local files next to them
			TransformerFactory factory = freebranch.main.XmlSecurity
					.transformerFactory(true);
			factory.setErrorListener(listener);
			// the URL as system id: xsl:include/import resolve next to it
			Transformer trans = factory.newTransformer(new StreamSource(xslt
					.toString()));
			trans.setErrorListener(listener);
			DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance();
			trans.setParameter("decimal_separator", String.valueOf(symbols
					.getDecimalSeparator()));
			trans.setParameter("grouping_separator", String.valueOf(symbols
					.getGroupingSeparator()));
			try (FileOutputStream out = new FileOutputStream(resultFile)) {
				trans.transform(freebranch.main.XmlSecurity.input(new StreamSource(
						new StringReader(xml.toString()))), new StreamResult(out));
			}
			if (isHtml(resultFile)) {
				File mapFile = map.getFile();
				String html = new String(Files.readAllBytes(resultFile
						.toPath()), StandardCharsets.UTF_8);
				Files.write(resultFile.toPath(), ExportWithXSLT.embedImages(
						html, mapFile != null ? mapFile.getParentFile() : null)
						.getBytes(StandardCharsets.UTF_8));
			}
			return null;
		} catch (TransformerException e) {
			problems.add(describe(e));
			return mostUseful(problems);
		} catch (StackOverflowError e) {
			// e.g. a template that calls itself without end
			return "The stylesheet recursed too deeply (a template that never stops calling itself?).";
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
			return problems.isEmpty() ? e.toString() : mostUseful(problems);
		}
	}

	public static boolean isHtml(File file) {
		String name = file.getName().toLowerCase(Locale.ROOT);
		return name.endsWith(".html") || name.endsWith(".htm");
	}
}
