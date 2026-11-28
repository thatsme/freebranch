<?xml version="1.0" encoding="UTF-8"?>
<!--
  OPML (1.0 / 2.0) to FreeBranch map.
  A single top-level outline becomes the root node; several become children
  of a root named after the OPML title. Links (url) and notes (_note) are
  kept. No colors or fonts are set, so the map uses the current style;
  branches deeper than two levels start folded.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
	<xsl:output method="xml" encoding="UTF-8" indent="yes"/>

	<xsl:template match="/">
		<map version="1.0.1">
			<xsl:apply-templates select="opml/body"/>
		</map>
	</xsl:template>

	<xsl:template match="body">
		<xsl:choose>
			<xsl:when test="count(outline) = 1">
				<xsl:apply-templates select="outline"/>
			</xsl:when>
			<xsl:otherwise>
				<node>
					<xsl:attribute name="TEXT">
						<xsl:choose>
							<xsl:when test="normalize-space(../head/title)">
								<xsl:value-of select="../head/title"/>
							</xsl:when>
							<xsl:otherwise>OPML</xsl:otherwise>
						</xsl:choose>
					</xsl:attribute>
					<xsl:apply-templates select="outline"/>
				</node>
			</xsl:otherwise>
		</xsl:choose>
	</xsl:template>

	<xsl:template match="outline">
		<node>
			<xsl:choose>
				<xsl:when test="@type='img' and @url">
					<xsl:attribute name="TEXT">
						<xsl:value-of select="concat('&lt;html&gt;&lt;img src=&quot;', @url, '&quot;&gt;')"/>
					</xsl:attribute>
				</xsl:when>
				<xsl:otherwise>
					<xsl:attribute name="TEXT">
						<xsl:value-of select="@text"/>
					</xsl:attribute>
					<xsl:if test="@url">
						<xsl:attribute name="LINK">
							<xsl:choose>
								<xsl:when test="contains(@url, '.opml') or contains(@url, '.OPML')">
									<xsl:value-of select="concat(@url, '.mm')"/>
								</xsl:when>
								<xsl:otherwise>
									<xsl:value-of select="@url"/>
								</xsl:otherwise>
							</xsl:choose>
						</xsl:attribute>
					</xsl:if>
				</xsl:otherwise>
			</xsl:choose>
			<xsl:if test="outline and count(ancestor::outline) &gt;= 2">
				<xsl:attribute name="FOLDED">true</xsl:attribute>
			</xsl:if>
			<!-- other outline attributes become properties -->
			<xsl:for-each select="@*[not(name() = 'text' or name() = 'type' or name() = 'url' or name() = '_note' or name() = 'created' or name() = 'isComment' or name() = 'isBreakpoint' or name() = 'htmlUrl' or name() = 'xmlUrl' or name() = 'description' or name() = 'title' or name() = 'language' or name() = 'version')]">
				<attribute NAME="{name()}" VALUE="{.}"/>
			</xsl:for-each>
			<xsl:if test="normalize-space(@_note)">
				<richcontent TYPE="NOTE">
					<html>
						<head/>
						<body>
							<p>
								<xsl:value-of select="@_note"/>
							</p>
						</body>
					</html>
				</richcontent>
			</xsl:if>
			<xsl:apply-templates select="outline"/>
		</node>
	</xsl:template>
</xsl:stylesheet>
