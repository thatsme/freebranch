<?xml version="1.0"?>
<!--
	Map as CSV (UTF-8): one row per node, the node text in the column of its
	level, then one column per property with its stored value. The header
	row (only when there are properties) names the property columns. Values
	containing commas, quotes or line breaks are quoted.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
	<xsl:output method="text" encoding="UTF-8"/>

	<!-- property names in order of first use (no key(): the XSLT engine of
	     Java does not apply keys in global variables) -->
	<xsl:variable name="names"
		select="//attribute[not(@NAME = preceding::attribute/@NAME)]/@NAME"/>

	<!-- number of level columns -->
	<xsl:variable name="levels">
		<xsl:for-each select="//node">
			<xsl:sort select="count(ancestor::node)" data-type="number" order="descending"/>
			<xsl:if test="position() = 1">
				<xsl:value-of select="count(ancestor::node) + 1"/>
			</xsl:if>
		</xsl:for-each>
	</xsl:variable>

	<xsl:template match="/">
		<xsl:if test="$names">
			<xsl:call-template name="commas">
				<xsl:with-param name="n" select="$levels - 1"/>
			</xsl:call-template>
			<xsl:for-each select="$names">
				<xsl:text>,</xsl:text>
				<xsl:call-template name="quote">
					<xsl:with-param name="s" select="string(.)"/>
				</xsl:call-template>
			</xsl:for-each>
			<xsl:text>&#xA;</xsl:text>
		</xsl:if>
		<xsl:apply-templates select="map/node"/>
	</xsl:template>

	<xsl:template match="node">
		<xsl:variable name="depth" select="count(ancestor::node)"/>
		<xsl:variable name="node" select="."/>
		<xsl:call-template name="commas">
			<xsl:with-param name="n" select="$depth"/>
		</xsl:call-template>
		<xsl:call-template name="quote">
			<xsl:with-param name="s" select="string(@TEXT)"/>
		</xsl:call-template>
		<xsl:if test="$names">
			<xsl:call-template name="commas">
				<xsl:with-param name="n" select="$levels - 1 - $depth"/>
			</xsl:call-template>
			<xsl:for-each select="$names">
				<xsl:variable name="name" select="string(.)"/>
				<xsl:text>,</xsl:text>
				<xsl:call-template name="quote">
					<xsl:with-param name="s"
						select="string($node/attribute[@NAME = $name]/@VALUE)"/>
				</xsl:call-template>
			</xsl:for-each>
		</xsl:if>
		<xsl:text>&#xA;</xsl:text>
		<xsl:apply-templates select="node"/>
	</xsl:template>

	<xsl:template name="commas">
		<xsl:param name="n"/>
		<xsl:if test="$n > 0">
			<xsl:text>,</xsl:text>
			<xsl:call-template name="commas">
				<xsl:with-param name="n" select="$n - 1"/>
			</xsl:call-template>
		</xsl:if>
	</xsl:template>

	<!-- a CSV field: quoted when needed, quotes doubled -->
	<xsl:template name="quote">
		<xsl:param name="s"/>
		<xsl:choose>
			<xsl:when test="contains($s, ',') or contains($s, '&quot;') or contains($s, '&#xA;') or contains($s, '&#xD;')">
				<xsl:text>"</xsl:text>
				<xsl:call-template name="double-quotes">
					<xsl:with-param name="s" select="$s"/>
				</xsl:call-template>
				<xsl:text>"</xsl:text>
			</xsl:when>
			<xsl:otherwise>
				<xsl:value-of select="$s"/>
			</xsl:otherwise>
		</xsl:choose>
	</xsl:template>

	<xsl:template name="double-quotes">
		<xsl:param name="s"/>
		<xsl:choose>
			<xsl:when test="contains($s, '&quot;')">
				<xsl:value-of select="substring-before($s, '&quot;')"/>
				<xsl:text>""</xsl:text>
				<xsl:call-template name="double-quotes">
					<xsl:with-param name="s" select="substring-after($s, '&quot;')"/>
				</xsl:call-template>
			</xsl:when>
			<xsl:otherwise>
				<xsl:value-of select="$s"/>
			</xsl:otherwise>
		</xsl:choose>
	</xsl:template>
</xsl:stylesheet>
