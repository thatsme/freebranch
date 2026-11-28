<?xml version="1.0" encoding="UTF-8" ?>

<!--
        : This code released under the GPL.
        : (http://www.gnu.org/copyleft/gpl.html)
    Document   : mm2text.xsl
    Created on : 01 February 2004, 17:17
    Author     : joerg feuerhake joerg.feuerhake@free-penguin.org
    Description: transforms freebranch mm format to text, handles crossrefs and adds numbering. feel free to customize it while leaving the ancient authors
                    mentioned. thank you
    ChangeLog:
    2026: UTF-8; one line per node; properties ("Name: value") and notes
          indented below the node.

    See: http://freemind.sourceforge.net/
-->

<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
<xsl:output method="text"  indent="no" encoding="UTF-8" />
<xsl:key name="refid" match="node" use="@ID" />

    <xsl:template match="/">
        <xsl:text>#MindMapExport FreeBranchVersion:</xsl:text><xsl:value-of select="map/@version"/>
        <xsl:text>&#xA;</xsl:text>
        <xsl:text>&#xA;</xsl:text><xsl:apply-templates select="map/node"/>
    </xsl:template>

<xsl:template match="node">
    <xsl:variable name="target" select="arrowlink/@DESTINATION"/>
    <xsl:number level="multiple" count="node" format="1"/><xsl:text> </xsl:text>
    <xsl:choose>
        <xsl:when test="@TEXT"><xsl:value-of select="@TEXT"/></xsl:when>
        <xsl:otherwise><xsl:value-of select="normalize-space(richcontent[@TYPE='NODE'])"/></xsl:otherwise>
    </xsl:choose>
        <xsl:if test="arrowlink/@DESTINATION != ''">
            <xsl:text> (see:</xsl:text>
            <xsl:for-each select="key('refid', $target)">
                <xsl:value-of select="@TEXT"/>
            </xsl:for-each>
            <xsl:text>)</xsl:text>
         </xsl:if>
    <xsl:text>&#xA;</xsl:text>
    <!-- properties: formatted value and totals when exported by FreeBranch -->
    <xsl:for-each select="attribute|total">
        <xsl:text>    </xsl:text><xsl:value-of select="@NAME"/><xsl:text>: </xsl:text>
        <xsl:choose>
            <xsl:when test="@DISPLAY"><xsl:value-of select="@DISPLAY"/></xsl:when>
            <xsl:otherwise><xsl:value-of select="@VALUE"/></xsl:otherwise>
        </xsl:choose>
        <xsl:text>&#xA;</xsl:text>
    </xsl:for-each>
    <xsl:if test="normalize-space(richcontent[@TYPE='NOTE']) != ''">
        <xsl:text>    </xsl:text><xsl:value-of select="normalize-space(richcontent[@TYPE='NOTE'])"/>
        <xsl:text>&#xA;</xsl:text>
    </xsl:if>
    <xsl:apply-templates select="node"/>
</xsl:template>

</xsl:stylesheet>
