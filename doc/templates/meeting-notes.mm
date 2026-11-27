<map version="1.0.1">
<attribute_registry>
<attribute_name NAME="Date" TYPE="date"/>
<attribute_name NAME="Due" TYPE="date"/>
<attribute_name NAME="Status" TYPE="choice"><attribute_value VALUE="open"/><attribute_value VALUE="done"/></attribute_name>
</attribute_registry>
<node TEXT="Meeting: topic">
<attribute NAME="map:theme" VALUE="modern"/>
<attribute NAME="Date" VALUE="2026-12-01"/>
<attribute NAME="Location" VALUE="Room or link"/>
<node TEXT="Attendees" POSITION="left">
<node TEXT="Name"/>
<node TEXT="Name"/>
</node>
<node TEXT="Agenda" POSITION="left">
<node TEXT="First topic"/>
<node TEXT="Second topic"/>
</node>
<node TEXT="Notes" POSITION="right">
<node TEXT="What was said"/>
</node>
<node TEXT="Decisions" POSITION="right">
<node TEXT="What was decided"><icon BUILTIN="button_ok"/></node>
</node>
<node TEXT="Action items" POSITION="right">
<node TEXT="What has to be done">
<attribute NAME="Owner" VALUE="Name"/>
<attribute NAME="Due" VALUE="2026-12-08"/>
<attribute NAME="Status" VALUE="open"/>
</node>
<node TEXT="Another task">
<attribute NAME="Owner" VALUE="Name"/>
<attribute NAME="Due" VALUE="2026-12-15"/>
<attribute NAME="Status" VALUE="open"/>
</node>
</node>
</node>
</map>
