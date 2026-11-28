<?xml version="1.0" encoding="UTF-8"?>
<!--
	Service ticket report: a printable HTML page from a ticket map.

	Conventions (see doc/examples/service-ticket.mm):
	- The root node is the ticket; its properties form the header
	  (Customer, Address, Opened, Technician...).
	- Root properties used for billing: Hours and Hourly rate (labour line),
	  VAT % and Currency.
	- A node with the properties Qty and Unit price is a line of the bill of
	  materials (optional: Code, Unit). Amount = Qty x Unit price is
	  computed here, as are the subtotal, VAT and total.
	- A node showing a picture becomes a photo; its note is the caption.
	- Every other node becomes a section with its note as text.

	Parameters (set by FreeBranch): decimal_separator and grouping_separator of
	the user's locale, for the computed amounts.
-->
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
	<xsl:output method="html" encoding="UTF-8" indent="yes"
		doctype-system="about:legacy-compat"/>

	<xsl:param name="decimal_separator" select="'.'"/>
	<xsl:param name="grouping_separator" select="','"/>

	<xsl:decimal-format name="dot" decimal-separator="." grouping-separator=","/>
	<xsl:decimal-format name="comma" decimal-separator="," grouping-separator="."/>

	<xsl:variable name="root" select="/map/node"/>
	<xsl:variable name="billing" select="'|Hours|Hourly rate|VAT %|Currency|'"/>
	<xsl:variable name="rows"
		select="//node[attribute[@NAME = 'Qty'] and attribute[@NAME = 'Unit price']]"/>
	<xsl:variable name="currency" select="string($root/attribute[@NAME = 'Currency']/@VALUE)"/>

	<!-- numbers as stored ("38.5"; "38,5" from older maps also works) -->
	<xsl:template name="num">
		<xsl:param name="v"/>
		<xsl:value-of select="number(translate(normalize-space($v), ',', '.'))"/>
	</xsl:template>

	<xsl:variable name="hours">
		<xsl:call-template name="num">
			<xsl:with-param name="v" select="$root/attribute[@NAME = 'Hours']/@VALUE"/>
		</xsl:call-template>
	</xsl:variable>
	<xsl:variable name="rate">
		<xsl:call-template name="num">
			<xsl:with-param name="v" select="$root/attribute[@NAME = 'Hourly rate']/@VALUE"/>
		</xsl:call-template>
	</xsl:variable>
	<xsl:variable name="vat">
		<xsl:call-template name="num">
			<xsl:with-param name="v" select="$root/attribute[@NAME = 'VAT %']/@VALUE"/>
		</xsl:call-template>
	</xsl:variable>
	<xsl:variable name="labour">
		<xsl:choose>
			<xsl:when test="string(number($hours)) != 'NaN' and string(number($rate)) != 'NaN'">
				<xsl:value-of select="$hours * $rate"/>
			</xsl:when>
			<xsl:otherwise>0</xsl:otherwise>
		</xsl:choose>
	</xsl:variable>
	<xsl:variable name="materials">
		<xsl:call-template name="sum-amounts">
			<xsl:with-param name="rows" select="$rows"/>
		</xsl:call-template>
	</xsl:variable>
	<xsl:variable name="subtotal" select="$materials + $labour"/>
	<xsl:variable name="vat-amount">
		<xsl:choose>
			<xsl:when test="string(number($vat)) != 'NaN'">
				<xsl:value-of select="$subtotal * $vat div 100"/>
			</xsl:when>
			<xsl:otherwise>0</xsl:otherwise>
		</xsl:choose>
	</xsl:variable>

	<!-- ================================================================ -->

	<xsl:template match="/">
		<html lang="en">
			<head>
				<meta charset="utf-8"/>
				<title><xsl:apply-templates select="$root" mode="text"/></title>
				<style>
					@page { size: A4; margin: 16mm 14mm; }
					body { font-family: "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
						color: #1f2937; max-width: 820px; margin: 24px auto; padding: 0 16px;
						font-size: 14px; line-height: 1.45; }
					header { border-bottom: 3px solid #2563eb; padding-bottom: 12px; margin-bottom: 18px; }
					.kind { text-transform: uppercase; letter-spacing: .08em; font-size: 11px; color: #2563eb; font-weight: 600; }
					h1 { font-size: 24px; margin: 2px 0 12px; }
					h2 { font-size: 17px; margin: 22px 0 8px; color: #111827; border-bottom: 1px solid #e5e7eb; padding-bottom: 3px; }
					h3 { font-size: 15px; margin: 14px 0 4px; }
					h4 { font-size: 14px; margin: 10px 0 4px; }
					h2, h3, h4 { break-after: avoid; }
					section.bill { break-inside: avoid; }
					.info { display: grid; grid-template-columns: repeat(2, 1fr); gap: 4px 28px; }
					.info div { display: flex; gap: 8px; }
					.info .n { color: #6b7280; min-width: 92px; }
					.props { font-size: 13px; color: #374151; margin: 2px 0 6px; }
					.props span.n { color: #6b7280; }
					.gallery { display: flex; flex-wrap: wrap; gap: 14px; margin: 8px 0; }
					figure { margin: 0; width: calc(50% - 7px); break-inside: avoid; }
					figure img { width: 100%; height: auto; border: 1px solid #d1d5db; border-radius: 4px; }
					figcaption { font-size: 12px; color: #4b5563; margin-top: 3px; }
					table.bom { width: 100%; border-collapse: collapse; margin-top: 6px; font-size: 13px; }
					table.bom th { text-align: left; color: #6b7280; font-weight: 600; border-bottom: 2px solid #d1d5db; padding: 5px 6px; }
					table.bom td { border-bottom: 1px solid #e5e7eb; padding: 5px 6px; vertical-align: top; }
					table.bom .r { text-align: right; white-space: nowrap; }
					table.bom tr.sum td { border-bottom: none; padding-top: 3px; padding-bottom: 3px; }
					table.bom tr.first td { border-top: 2px solid #d1d5db; padding-top: 7px; }
					table.bom tr.total td { font-weight: 700; font-size: 15px; border-top: 2px solid #1f2937; }
					.sign { display: flex; gap: 40px; margin-top: 46px; break-inside: avoid; }
					.sign div { flex: 1; border-top: 1px solid #9ca3af; padding-top: 4px; font-size: 12px; color: #6b7280; }
				</style>
			</head>
			<body>
				<header>
					<div class="kind">Service ticket</div>
					<h1><xsl:apply-templates select="$root" mode="text"/></h1>
					<div class="info">
						<xsl:for-each select="$root/attribute[not(contains($billing, concat('|', @NAME, '|')))]">
							<div><span class="n"><xsl:value-of select="@NAME"/></span>
								<span><xsl:call-template name="value"/></span></div>
						</xsl:for-each>
					</div>
				</header>
				<xsl:call-template name="note"/>
				<xsl:apply-templates select="$root/node" mode="section">
					<xsl:with-param name="level" select="2"/>
				</xsl:apply-templates>
				<xsl:call-template name="bill"/>
				<div class="sign">
					<div>Technician
						<xsl:if test="$root/attribute[@NAME = 'Technician']">
							(<xsl:value-of select="$root/attribute[@NAME = 'Technician']/@VALUE"/>)
						</xsl:if>
					</div>
					<div>Customer</div>
				</div>
			</body>
		</html>
	</xsl:template>

	<!-- sections ======================================================= -->

	<xsl:template match="node" mode="section">
		<xsl:param name="level"/>
		<xsl:choose>
			<!-- a line of the bill: in the table -->
			<xsl:when test="attribute[@NAME = 'Qty'] and attribute[@NAME = 'Unit price']"/>
			<!-- a node holding only lines of the bill: the table's title -->
			<xsl:when test="node and not(node[not(attribute[@NAME = 'Qty'] and attribute[@NAME = 'Unit price'])])"/>
			<xsl:when test="richcontent[@TYPE = 'NODE']//img">
				<div class="gallery"><xsl:apply-templates select="." mode="figure"/></div>
			</xsl:when>
			<xsl:otherwise>
				<section>
					<xsl:element name="h{$level}">
						<xsl:apply-templates select="." mode="text"/>
					</xsl:element>
					<xsl:if test="attribute">
						<div class="props">
							<xsl:for-each select="attribute">
								<xsl:if test="position() > 1"> · </xsl:if>
								<span class="n"><xsl:value-of select="@NAME"/>: </span>
								<xsl:call-template name="value"/>
							</xsl:for-each>
						</div>
					</xsl:if>
					<xsl:call-template name="note"/>
					<xsl:if test="node[richcontent[@TYPE = 'NODE']//img]">
						<div class="gallery">
							<xsl:apply-templates select="node[richcontent[@TYPE = 'NODE']//img]" mode="figure"/>
						</div>
					</xsl:if>
					<xsl:apply-templates select="node[not(richcontent[@TYPE = 'NODE']//img)]" mode="section">
						<xsl:with-param name="level" select="$level + 1 - floor($level div 4)"/>
					</xsl:apply-templates>
				</section>
			</xsl:otherwise>
		</xsl:choose>
	</xsl:template>

	<xsl:template match="node" mode="figure">
		<figure>
			<img alt="">
				<xsl:attribute name="src">
					<xsl:value-of select="(richcontent[@TYPE = 'NODE']//img/@src)[1]"/>
				</xsl:attribute>
			</img>
			<xsl:if test="normalize-space(richcontent[@TYPE = 'NOTE']) != ''">
				<figcaption><xsl:value-of select="normalize-space(richcontent[@TYPE = 'NOTE'])"/></figcaption>
			</xsl:if>
		</figure>
	</xsl:template>

	<!-- the note's paragraphs -->
	<xsl:template name="note">
		<xsl:copy-of select="richcontent[@TYPE = 'NOTE']/html/body/node()"/>
	</xsl:template>

	<xsl:template match="node" mode="text">
		<xsl:choose>
			<xsl:when test="@TEXT"><xsl:value-of select="@TEXT"/></xsl:when>
			<xsl:otherwise><xsl:value-of select="normalize-space(richcontent[@TYPE = 'NODE'])"/></xsl:otherwise>
		</xsl:choose>
	</xsl:template>

	<!-- formatted value (from FreeBranch's export), else the stored one -->
	<xsl:template name="value">
		<xsl:choose>
			<xsl:when test="@DISPLAY"><xsl:value-of select="@DISPLAY"/></xsl:when>
			<xsl:otherwise><xsl:value-of select="@VALUE"/></xsl:otherwise>
		</xsl:choose>
	</xsl:template>

	<!-- bill ============================================================ -->

	<xsl:template name="bill">
		<xsl:if test="$rows or $labour > 0">
			<section class="bill">
				<h2>
					<xsl:choose>
						<xsl:when test="$rows"><xsl:apply-templates select="$rows[1]/.." mode="text"/></xsl:when>
						<xsl:otherwise>Costs</xsl:otherwise>
					</xsl:choose>
				</h2>
				<table class="bom">
					<tr><th>Code</th><th>Description</th><th class="r">Qty</th><th>Unit</th>
						<th class="r">Unit price</th><th class="r">Amount</th></tr>
					<xsl:for-each select="$rows">
						<xsl:variable name="qty">
							<xsl:call-template name="num"><xsl:with-param name="v" select="attribute[@NAME = 'Qty']/@VALUE"/></xsl:call-template>
						</xsl:variable>
						<xsl:variable name="price">
							<xsl:call-template name="num"><xsl:with-param name="v" select="attribute[@NAME = 'Unit price']/@VALUE"/></xsl:call-template>
						</xsl:variable>
						<tr>
							<td><xsl:value-of select="attribute[@NAME = 'Code']/@VALUE"/></td>
							<td><xsl:apply-templates select="." mode="text"/></td>
							<td class="r"><xsl:call-template name="quantity"><xsl:with-param name="x" select="$qty"/></xsl:call-template></td>
							<td><xsl:value-of select="attribute[@NAME = 'Unit']/@VALUE"/></td>
							<td class="r"><xsl:call-template name="money"><xsl:with-param name="x" select="$price"/></xsl:call-template></td>
							<td class="r"><xsl:call-template name="money"><xsl:with-param name="x" select="$qty * $price"/></xsl:call-template></td>
						</tr>
					</xsl:for-each>
					<xsl:if test="$labour > 0">
						<tr>
							<td></td>
							<td>Labour</td>
							<td class="r"><xsl:call-template name="quantity"><xsl:with-param name="x" select="$hours"/></xsl:call-template></td>
							<td>h</td>
							<td class="r"><xsl:call-template name="money"><xsl:with-param name="x" select="$rate"/></xsl:call-template></td>
							<td class="r"><xsl:call-template name="money"><xsl:with-param name="x" select="$labour"/></xsl:call-template></td>
						</tr>
					</xsl:if>
					<tr class="sum first"><td colspan="5" class="r">Subtotal</td>
						<td class="r"><xsl:call-template name="money"><xsl:with-param name="x" select="$subtotal"/></xsl:call-template></td></tr>
					<xsl:if test="string(number($vat)) != 'NaN'">
						<tr class="sum"><td colspan="5" class="r">VAT <xsl:value-of select="$vat"/> %</td>
							<td class="r"><xsl:call-template name="money"><xsl:with-param name="x" select="$vat-amount"/></xsl:call-template></td></tr>
					</xsl:if>
					<tr class="sum total"><td colspan="5" class="r">Total<xsl:if test="$currency != ''"> (<xsl:value-of select="$currency"/>)</xsl:if></td>
						<td class="r"><xsl:call-template name="money"><xsl:with-param name="x" select="$subtotal + $vat-amount"/></xsl:call-template></td></tr>
				</table>
			</section>
		</xsl:if>
	</xsl:template>

	<!-- sum of Qty x Unit price over the rows -->
	<xsl:template name="sum-amounts">
		<xsl:param name="rows"/>
		<xsl:param name="acc" select="0"/>
		<xsl:choose>
			<xsl:when test="$rows">
				<xsl:variable name="qty">
					<xsl:call-template name="num"><xsl:with-param name="v" select="$rows[1]/attribute[@NAME = 'Qty']/@VALUE"/></xsl:call-template>
				</xsl:variable>
				<xsl:variable name="price">
					<xsl:call-template name="num"><xsl:with-param name="v" select="$rows[1]/attribute[@NAME = 'Unit price']/@VALUE"/></xsl:call-template>
				</xsl:variable>
				<xsl:call-template name="sum-amounts">
					<xsl:with-param name="rows" select="$rows[position() > 1]"/>
					<xsl:with-param name="acc">
						<xsl:choose>
							<xsl:when test="string(number($qty * $price)) != 'NaN'"><xsl:value-of select="$acc + $qty * $price"/></xsl:when>
							<xsl:otherwise><xsl:value-of select="$acc"/></xsl:otherwise>
						</xsl:choose>
					</xsl:with-param>
				</xsl:call-template>
			</xsl:when>
			<xsl:otherwise><xsl:value-of select="$acc"/></xsl:otherwise>
		</xsl:choose>
	</xsl:template>

	<!-- 1234.5 as "1,234.50" or "1.234,50" (the user's locale) -->
	<xsl:template name="money">
		<xsl:param name="x"/>
		<xsl:choose>
			<xsl:when test="string(number($x)) = 'NaN'"></xsl:when>
			<xsl:when test="$decimal_separator = ','"><xsl:value-of select="format-number($x, '#.##0,00', 'comma')"/></xsl:when>
			<xsl:otherwise><xsl:value-of select="format-number($x, '#,##0.00', 'dot')"/></xsl:otherwise>
		</xsl:choose>
	</xsl:template>

	<xsl:template name="quantity">
		<xsl:param name="x"/>
		<xsl:choose>
			<xsl:when test="string(number($x)) = 'NaN'"></xsl:when>
			<xsl:when test="$decimal_separator = ','"><xsl:value-of select="format-number($x, '#.##0,##', 'comma')"/></xsl:when>
			<xsl:otherwise><xsl:value-of select="format-number($x, '#,##0.##', 'dot')"/></xsl:otherwise>
		</xsl:choose>
	</xsl:template>
</xsl:stylesheet>
