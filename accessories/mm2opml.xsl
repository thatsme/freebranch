<?xml version="1.0" encoding="UTF-8"?>
<!--
  FreeMind map to OPML 2.0.
  The root node becomes the title and the single top-level outline. Formatted
  (HTML) node text is exported as plain text, links as url (type="link"),
  notes as the _note attribute used by common outliners.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
	<xsl:output method="xml" encoding="UTF-8" indent="yes"/>

	<xsl:template match="/">
		<opml version="2.0">
			<head>
				<title>
					<xsl:apply-templates select="map/node" mode="text"/>
				</title>
			</head>
			<body>
				<xsl:apply-templates select="map/node"/>
			</body>
		</opml>
	</xsl:template>

	<xsl:template match="node">
		<xsl:variable name="text">
			<xsl:apply-templates select="." mode="text"/>
		</xsl:variable>
		<xsl:variable name="image" select="(richcontent[@TYPE='NODE']//img/@src)[1]"/>
		<outline>
			<xsl:attribute name="text">
				<xsl:value-of select="$text"/>
			</xsl:attribute>
			<xsl:if test="not(normalize-space($text)) and $image">
				<!-- picture-only node (read back by opml2mm) -->
				<xsl:attribute name="type">img</xsl:attribute>
				<xsl:attribute name="url">
					<xsl:value-of select="$image"/>
				</xsl:attribute>
			</xsl:if>
			<xsl:if test="@LINK and (normalize-space($text) or not($image))">
				<xsl:attribute name="type">link</xsl:attribute>
				<xsl:attribute name="url">
					<xsl:value-of select="@LINK"/>
				</xsl:attribute>
			</xsl:if>
			<xsl:if test="richcontent[@TYPE='NOTE']">
				<xsl:attribute name="_note">
					<xsl:value-of select="normalize-space(richcontent[@TYPE='NOTE'])"/>
				</xsl:attribute>
			</xsl:if>
			<xsl:apply-templates select="node"/>
		</outline>
	</xsl:template>

	<!-- plain text of a node: TEXT attribute or its formatted content -->
	<xsl:template match="node" mode="text">
		<xsl:choose>
			<xsl:when test="@TEXT">
				<xsl:value-of select="@TEXT"/>
			</xsl:when>
			<xsl:otherwise>
				<xsl:value-of select="normalize-space(richcontent[@TYPE='NODE'])"/>
			</xsl:otherwise>
		</xsl:choose>
	</xsl:template>
</xsl:stylesheet>
