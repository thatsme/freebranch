<map version="1.0.1">
<!-- Example map: a software specification. Requirements carry properties (priority, status, estimate, due date); estimates add up on the parent nodes; nodes with a status or a due date appear in the Tasks tab. -->
<attribute_registry>
<attribute_name NAME="Priority" TYPE="choice"><attribute_value VALUE="must"/><attribute_value VALUE="should"/><attribute_value VALUE="could"/><attribute_value VALUE="won't"/></attribute_name>
<attribute_name NAME="Status" TYPE="choice"><attribute_value VALUE="proposed"/><attribute_value VALUE="approved"/><attribute_value VALUE="in progress"/><attribute_value VALUE="done"/></attribute_name>
<attribute_name NAME="Estimate (days)" TYPE="number"/>
<attribute_name NAME="Due" TYPE="date"/>
</attribute_registry>
<node ID="ID_root" TEXT="Room booking app: specification" COLOR="#ffffff" BACKGROUND_COLOR="#1b2631" STYLE="bubble">
<font NAME="SansSerif" SIZE="22" BOLD="true"/>
<richcontent TYPE="NOTE"><html><head/><body><p>Version 0.3, draft. An app for booking the meeting rooms of a company: see free rooms, book one, get a reminder, cancel. The estimates of the requirements add up on the branches above them.</p></body></html></richcontent>
<node ID="ID_goals" TEXT="Goals" POSITION="right" COLOR="#1e8449">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#1e8449" WIDTH="2"/>
<node TEXT="Book a room in under 30 seconds"/>
<node TEXT="No double bookings"/>
<node TEXT="Rooms are not left empty when a meeting is cancelled"/>
</node>
<node ID="ID_users" TEXT="Users" POSITION="right" COLOR="#2874a6">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#2874a6" WIDTH="2"/>
<node TEXT="Employee: books and cancels rooms"/>
<node TEXT="Office manager: manages rooms and opening hours"/>
<node TEXT="Reception: sees today's bookings"/>
</node>
<node ID="ID_fr" TEXT="Functional requirements" POSITION="right" COLOR="#ffffff" BACKGROUND_COLOR="#117a65" STYLE="bubble">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge STYLE="horizontal" COLOR="#117a65" WIDTH="2"/>
<node ID="ID_fr1" TEXT="FR-1 Log in with the company account">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
<attribute NAME="Priority" VALUE="must"/>
<attribute NAME="Status" VALUE="approved"/>
<attribute NAME="Estimate (days)" VALUE="3"/>
<attribute NAME="Due" VALUE="2026-12-11"/>
</node>
<node ID="ID_fr2" TEXT="FR-2 See free rooms by time and size">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
<attribute NAME="Priority" VALUE="must"/>
<attribute NAME="Status" VALUE="in progress"/>
<attribute NAME="Estimate (days)" VALUE="5"/>
<attribute NAME="Due" VALUE="2026-12-18"/>
<arrowlink DESTINATION="ID_fr1" ENDARROW="Default" ID="Arrow_ID_fr2_fr1" MIDDLE_LABEL="depends on" STARTARROW="None"/>
<richcontent TYPE="NOTE"><html><head/><body><p><b>Acceptance criteria</b></p><ul><li>Filter by date, start time, duration and number of people.</li><li>A room booked by someone else is shown as taken.</li><li>The list updates within 2 seconds.</li></ul></body></html></richcontent>
</node>
<node ID="ID_fr3" TEXT="FR-3 Book a room">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
<attribute NAME="Priority" VALUE="must"/>
<attribute NAME="Status" VALUE="proposed"/>
<attribute NAME="Estimate (days)" VALUE="4"/>
<attribute NAME="Due" VALUE="2026-12-22"/>
<arrowlink DESTINATION="ID_fr2" ENDARROW="Default" ID="Arrow_ID_fr3_fr2" MIDDLE_LABEL="depends on" STARTARROW="None"/>
<richcontent TYPE="NOTE"><html><head/><body><p><b>Acceptance criteria</b></p><ul><li>Two people booking the same room at the same time: only one booking succeeds, the other sees a clear message.</li><li>The booking appears in the user's calendar.</li></ul></body></html></richcontent>
</node>
<node ID="ID_fr4" TEXT="FR-4 Reminder 15 minutes before">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
<attribute NAME="Priority" VALUE="should"/>
<attribute NAME="Status" VALUE="proposed"/>
<attribute NAME="Estimate (days)" VALUE="2"/>
</node>
<node ID="ID_fr5" TEXT="FR-5 Release the room if nobody checks in">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
<attribute NAME="Priority" VALUE="could"/>
<attribute NAME="Status" VALUE="proposed"/>
<attribute NAME="Estimate (days)" VALUE="3"/>
</node>
</node>
<node ID="ID_nfr" TEXT="Non-functional requirements" POSITION="left" COLOR="#ca6f1e">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#ca6f1e" WIDTH="2"/>
<node TEXT="Works on phones and desktop browsers"/>
<node TEXT="Response time under 2 seconds"/>
<node TEXT="Data stays in the EU (GDPR)" COLOR="#b03a2e">
<font NAME="SansSerif" SIZE="12" BOLD="true"/>
<icon BUILTIN="messagebox_warning"/>
</node>
<node TEXT="Available 7:00 to 20:00 on working days"/>
</node>
<node ID="ID_data" TEXT="Data model" POSITION="left" COLOR="#6c3483">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#6c3483" WIDTH="2"/>
<node TEXT="Room" COLOR="#6c3483">
<font NAME="Monospaced" SIZE="13" BOLD="true"/>
<node TEXT="name, floor, seats, equipment"/>
</node>
<node TEXT="Booking" COLOR="#6c3483">
<font NAME="Monospaced" SIZE="13" BOLD="true"/>
<node TEXT="room, user, start, end, checked in"/>
</node>
<node TEXT="User" COLOR="#6c3483">
<font NAME="Monospaced" SIZE="13" BOLD="true"/>
<node TEXT="name, e-mail, department"/>
</node>
</node>
<node ID="ID_questions" TEXT="Open questions" POSITION="left" COLOR="#d35400">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#d35400" WIDTH="2"/>
<node ID="ID_q1" TEXT="How does a user check in: QR code or button?" COLOR="#d35400">
<font NAME="SansSerif" SIZE="12" ITALIC="true"/>
<icon BUILTIN="help"/>
</node>
<node TEXT="May reception book for visitors?" COLOR="#d35400">
<font NAME="SansSerif" SIZE="12" ITALIC="true"/>
<icon BUILTIN="help"/>
</node>
</node>
<node ID="ID_out" TEXT="Out of scope" POSITION="left" FOLDED="true" COLOR="#7f8c8d">
<font NAME="SansSerif" SIZE="14" ITALIC="true"/>
<edge COLOR="#bdc3c7"/>
<node TEXT="Catering orders"/>
<node TEXT="Parking spaces"/>
</node>
<node ID="ID_try" TEXT="Try this" POSITION="right" COLOR="#555555" BACKGROUND_COLOR="#fcf3cf" STYLE="bubble">
<font NAME="SansSerif" SIZE="14" BOLD="true"/>
<edge COLOR="#d4ac0d" WIDTH="2"/>
<node TEXT="Select a requirement and open the side bar (View menu): the Properties tab shows its priority, status and estimate"/>
<node TEXT="The Tasks tab of the side bar lists the requirements by due date; tick one to mark it done"/>
<node TEXT="Select &quot;Functional requirements&quot;: its Properties tab shows the sum (&#931;) of the estimates below it"/>
<node TEXT="Read the acceptance criteria: the note of FR-2 or FR-3 (View &gt; Note window)"/>
<node TEXT="Share the specification: File &gt; Export &gt; As Markdown..."/>
</node>
</node>
</map>
