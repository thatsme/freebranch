<map version="1.0.1">
<!-- Example map: a service ticket. File > Export > Report: ticket-report turns it into a printable report (map setting map:report). -->
<attribute_registry>
<attribute_name NAME="Status" TYPE="choice"><attribute_value VALUE="open"/><attribute_value VALUE="in progress"/><attribute_value VALUE="closed"/></attribute_name>
<attribute_name NAME="Priority" TYPE="choice"><attribute_value VALUE="low"/><attribute_value VALUE="normal"/><attribute_value VALUE="high"/></attribute_name>
<attribute_name NAME="Opened" TYPE="date"/>
<attribute_name NAME="Closed" TYPE="date"/>
<attribute_name NAME="Hours" TYPE="number" SUM="false"/>
<attribute_name NAME="Hourly rate" TYPE="number" SUM="false"/>
<attribute_name NAME="VAT %" TYPE="number" SUM="false"/>
<attribute_name NAME="Qty" TYPE="number" SUM="false"/>
<attribute_name NAME="Unit price" TYPE="number" SUM="false"/>
</attribute_registry>
<node TEXT="Ticket 2026-0142: boiler not heating">
<attribute NAME="Customer" VALUE="Rossi Bakery"/>
<attribute NAME="Address" VALUE="Via Roma 12, Udine"/>
<attribute NAME="Contact" VALUE="Laura Rossi"/>
<attribute NAME="Opened" VALUE="2026-11-25"/>
<attribute NAME="Closed" VALUE="2026-11-26"/>
<attribute NAME="Status" VALUE="closed"/>
<attribute NAME="Priority" VALUE="high"/>
<attribute NAME="Technician" VALUE="Marco Bianchi"/>
<attribute NAME="Hours" VALUE="3.5"/>
<attribute NAME="Hourly rate" VALUE="55"/>
<attribute NAME="VAT %" VALUE="22"/>
<attribute NAME="Currency" VALUE="EUR"/>
<attribute NAME="map:report" VALUE="ticket-report.xsl"/>
<node TEXT="Problem reported" POSITION="right">
<richcontent TYPE="NOTE"><html><head/><body><p>The wall-mounted gas boiler in the bakery shows error E10 (low water pressure) and does not heat water since the early morning. The customer topped up the pressure twice; it dropped again within an hour. Water was seen under the boiler.</p></body></html></richcontent>
</node>
<node TEXT="Work performed" POSITION="right">
<node TEXT="Diagnosis">
<richcontent TYPE="NOTE"><html><head/><body><p>System pressure 0.4 bar (nominal 1.2 to 1.5 bar). The pressure relief valve was dripping continuously and its body was corroded. The pilot thermocouple gave an unstable reading.</p></body></html></richcontent>
</node>
<node TEXT="Repair">
<richcontent TYPE="NOTE"><html><head/><body><p>Isolated and drained the heating circuit. Replaced the pressure relief valve and its gaskets, renewed 1.5 m of the 15 mm copper discharge pipe, and replaced the pilot thermocouple.</p></body></html></richcontent>
</node>
<node TEXT="Test and handover">
<richcontent TYPE="NOTE"><html><head/><body><p>Refilled to 1.4 bar and bled the radiators. Pressure stable for 60 minutes, no leaks, hot water at 55 &#176;C. Explained the pressure gauge to the customer.</p></body></html></richcontent>
</node>
</node>
<node TEXT="Pictures" POSITION="left">
<node>
<richcontent TYPE="NODE"><html><head/><body><img src="pictures/valve-before.png" width="320" height="200"/></body></html></richcontent>
<richcontent TYPE="NOTE"><html><head/><body><p>Corroded relief valve before the repair: water dripping on the floor.</p></body></html></richcontent>
</node>
<node>
<richcontent TYPE="NODE"><html><head/><body><img src="pictures/valve-after.png" width="320" height="200"/></body></html></richcontent>
<richcontent TYPE="NOTE"><html><head/><body><p>New pressure relief valve installed and tested.</p></body></html></richcontent>
</node>
</node>
<node TEXT="Bill of materials" POSITION="left">
<node TEXT="Pressure relief valve 3/4&quot;">
<attribute NAME="Code" VALUE="PRV-34"/>
<attribute NAME="Qty" VALUE="1"/>
<attribute NAME="Unit" VALUE="pc"/>
<attribute NAME="Unit price" VALUE="38.5"/>
</node>
<node TEXT="Gasket set">
<attribute NAME="Code" VALUE="GS-12"/>
<attribute NAME="Qty" VALUE="2"/>
<attribute NAME="Unit" VALUE="set"/>
<attribute NAME="Unit price" VALUE="4.2"/>
</node>
<node TEXT="Thermocouple">
<attribute NAME="Code" VALUE="TC-900"/>
<attribute NAME="Qty" VALUE="1"/>
<attribute NAME="Unit" VALUE="pc"/>
<attribute NAME="Unit price" VALUE="24.9"/>
</node>
<node TEXT="Copper pipe 15 mm">
<attribute NAME="Code" VALUE="CU-15"/>
<attribute NAME="Qty" VALUE="1.5"/>
<attribute NAME="Unit" VALUE="m"/>
<attribute NAME="Unit price" VALUE="9.8"/>
</node>
</node>
</node>
</map>
