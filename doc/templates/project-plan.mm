<map version="1.0.1">
<attribute_registry>
<attribute_name NAME="Status" TYPE="choice"><attribute_value VALUE="to do"/><attribute_value VALUE="in progress"/><attribute_value VALUE="done"/></attribute_name>
<attribute_name NAME="Due" TYPE="date"/>
<attribute_name NAME="Days" TYPE="number"/>
</attribute_registry>
<node TEXT="Project name">
<attribute NAME="map:theme" VALUE="blueprint"/>
<node TEXT="Goals" POSITION="left">
<node TEXT="What the project achieves"/>
<node TEXT="How we measure success"/>
</node>
<node TEXT="Team" POSITION="left">
<node TEXT="Name: role"/>
</node>
<node TEXT="Risks" POSITION="left">
<node TEXT="Risk and what we do about it"><icon BUILTIN="messagebox_warning"/></node>
</node>
<node TEXT="Phase 1: plan" POSITION="right">
<node TEXT="Task">
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2026-12-11"/>
<attribute NAME="Days" VALUE="3"/>
</node>
<node TEXT="Task">
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2026-12-18"/>
<attribute NAME="Days" VALUE="2"/>
</node>
</node>
<node TEXT="Phase 2: build" POSITION="right">
<node TEXT="Task">
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2027-01-15"/>
<attribute NAME="Days" VALUE="10"/>
</node>
</node>
<node TEXT="Phase 3: deliver" POSITION="right">
<node TEXT="Task">
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2027-01-29"/>
<attribute NAME="Days" VALUE="4"/>
</node>
</node>
</node>
</map>
