<map version="1.0.1">
<attribute_registry>
<attribute_name NAME="Status" TYPE="choice"><attribute_value VALUE="to do"/><attribute_value VALUE="done"/></attribute_name>
<attribute_name NAME="Due" TYPE="date"/>
</attribute_registry>
<node TEXT="Subject: topic">
<attribute NAME="map:theme" VALUE="notebook"/>
<node TEXT="Key concepts" POSITION="right">
<node TEXT="Concept"><richcontent TYPE="NOTE"><html><head/><body><p>Explain the concept in your own words.</p></body></html></richcontent></node>
<node TEXT="Concept"/>
</node>
<node TEXT="Definitions" POSITION="right">
<node TEXT="Term: meaning"/>
</node>
<node TEXT="Examples" POSITION="right">
<node TEXT="Example"/>
</node>
<node TEXT="Questions to review" POSITION="left">
<node TEXT="A question for the test?" FOLDED="true"><icon BUILTIN="help"/>
<node TEXT="The answer, folded under the question"/>
</node>
</node>
<node TEXT="Revision plan" POSITION="left">
<node TEXT="Read the chapter again">
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2026-12-03"/>
</node>
<node TEXT="Test">
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2026-12-10"/>
</node>
</node>
</node>
</map>
