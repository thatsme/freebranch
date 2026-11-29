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

import java.io.File;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;

import javax.xml.transform.Transformer;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import com.sun.net.httpserver.HttpServer;

import freebranch.main.HtmlTools;
import freebranch.main.Tools;
import freebranch.main.XmlSecurity;
import freebranch.modes.mindmapmode.MindMapMapModel;

/**
 * Documents from other people (a downloaded or shared map, an OPML file)
 * may not read local files or reach the network through a DTD or an
 * external entity.
 */
public class XmlSecurityTests extends FreeBranchTestBase {

	private static final String SECRET = "secret-7f3a9c";
	private HttpServer mServer;
	private final AtomicInteger mRequests = new AtomicInteger();
	private File mSecretFile;

	public XmlSecurityTests(String name) {
		super(name);
	}

	protected void setUp() throws Exception {
		super.setUp();
		mServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		mServer.createContext("/", exchange -> {
			mRequests.incrementAndGet();
			byte[] dtd = "<!ENTITY remote 'fetched'>".getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(200, dtd.length);
			exchange.getResponseBody().write(dtd);
			exchange.close();
		});
		mServer.start();
		mSecretFile = File.createTempFile("xmlsecurity", ".txt");
		Files.write(mSecretFile.toPath(), SECRET.getBytes(StandardCharsets.UTF_8));
	}

	protected void tearDown() throws Exception {
		mServer.stop(0);
		mSecretFile.delete();
		super.tearDown();
	}

	private String dtdUrl() {
		return "http://127.0.0.1:" + mServer.getAddress().getPort() + "/x.dtd";
	}

	/** A map in an old format, which is converted with XSLT on opening. */
	private String hostileOldMap() {
		return "<?xml version=\"1.0\"?>\n<!DOCTYPE map SYSTEM \"" + dtdUrl()
				+ "\" [<!ENTITY local SYSTEM \"" + mSecretFile.toURI()
				+ "\">]>\n<map version=\"0.7.1\"><node TEXT=\"x\"><hook NAME="
				+ "\"accessories/plugins/NodeNote.properties\"><text>&local;"
				+ "</text></hook></node></map>";
	}

	/** The same map is a real leak with the Java runtime's defaults. */
	public void testHostileMapLeaksWithoutHardening() throws Exception {
		StringWriter out = new StringWriter();
		javax.xml.transform.TransformerFactory.newDefaultInstance()
				.newTransformer().transform(new StreamSource(new StringReader(
						hostileOldMap())), new StreamResult(out));
		assertTrue(out.toString(), out.toString().indexOf(SECRET) >= 0);
		assertTrue("DTD fetched", mRequests.get() > 0);
		mRequests.set(0);
	}

	public void testOldMapConversionReadsNothingExternal() throws Exception {
		Reader converted = Tools.getUpdateReader(new StringReader(
				hostileOldMap()), MindMapMapModel.FREEBRANCH_VERSION_UPDATER_XSLT,
				getFrame());
		String result = Tools.getFile(converted);
		assertTrue("no local file in " + result, result.indexOf(SECRET) < 0);
		assertEquals("no network access", 0, mRequests.get());
	}

	public void testOldMapConversionStillWorks() throws Exception {
		Reader converted = Tools.getUpdateReader(new StringReader(
				"<map version=\"0.7.1\"><node TEXT=\"plain\"/></map>"),
				MindMapMapModel.FREEBRANCH_VERSION_UPDATER_XSLT, getFrame());
		assertTrue(Tools.getFile(converted).indexOf("plain") >= 0);
	}

	public void testTransformRefusesDoctype() throws Exception {
		Transformer t = XmlSecurity.transformerFactory().newTransformer();
		StringWriter out = new StringWriter();
		try {
			t.transform(XmlSecurity.input(new StreamSource(new StringReader(
					hostileOldMap()))), new StreamResult(out));
			fail("DOCTYPE accepted: " + out);
		} catch (Exception expected) {
		}
		assertTrue(out.toString().indexOf(SECRET) < 0);
		assertEquals("no network access", 0, mRequests.get());
	}

	public void testOpmlDoctypeAcceptedButNotLoaded() throws Exception {
		String opml = "<?xml version=\"1.0\"?>\n<!DOCTYPE opml SYSTEM \""
				+ dtdUrl() + "\">\n<opml version=\"2.0\"><body>"
				+ "<outline text=\"a\"/></body></opml>";
		Transformer t = XmlSecurity.transformerFactory().newTransformer();
		StringWriter out = new StringWriter();
		t.transform(XmlSecurity.input(new StreamSource(new StringReader(opml)),
				true), new StreamResult(out));
		assertTrue(out.toString().indexOf("outline") >= 0);
		assertEquals("no network access", 0, mRequests.get());
	}

	public void testStylesheetCannotFetch() throws Exception {
		String xsl = "<xsl:stylesheet version=\"1.0\" xmlns:xsl=\"http://www.w3.org/1999/XSL/Transform\">"
				+ "<xsl:template match=\"/\"><xsl:copy-of select=\"document('"
				+ dtdUrl() + "')\"/><xsl:copy-of select=\"document('"
				+ mSecretFile.toURI() + "')\"/></xsl:template></xsl:stylesheet>";
		StringWriter out = new StringWriter();
		try {
			XmlSecurity.transformerFactory().newTransformer(
					new StreamSource(new StringReader(xsl))).transform(
					new StreamSource(new StringReader("<a/>")),
					new StreamResult(out));
		} catch (Exception expected) {
		}
		assertTrue(out.toString().indexOf(SECRET) < 0);
		assertEquals("no network access", 0, mRequests.get());
	}

	public void testNodeHtmlCheckLoadsNothing() {
		String html = "<!DOCTYPE html SYSTEM \"" + dtdUrl() + "\"><html><body>x</body></html>";
		HtmlTools.getInstance().isWellformedXml(html);
		assertEquals("no network access", 0, mRequests.get());
	}
}
