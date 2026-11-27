<map version="1.0.1">
<!-- Example map: study notes for a school topic, with a self-test (answers folded) and a revision plan that appears in the Tasks tab. -->
<attribute_registry>
<attribute_name NAME="Status" TYPE="choice"><attribute_value VALUE="to do"/><attribute_value VALUE="done"/></attribute_name>
<attribute_name NAME="Due" TYPE="date"/>
</attribute_registry>
<node ID="ID_root" TEXT="Photosynthesis" COLOR="#ffffff" BACKGROUND_COLOR="#196f3d" STYLE="bubble">
<font NAME="Serif" SIZE="26" BOLD="true"/>
<richcontent TYPE="NOTE"><html><head/><body><p>Biology, chapter 7. How plants turn light into food. Read the branches clockwise; then cover the answers in "Quiz yourself" and test what you remember.</p></body></html></richcontent>
<node ID="ID_def" TEXT="What it is" POSITION="right" COLOR="#196f3d">
<font NAME="Serif" SIZE="18" BOLD="true"/>
<edge COLOR="#27ae60" WIDTH="4"/>
<node TEXT="Plants, algae and some bacteria make sugar from light, water and carbon dioxide">
<font NAME="SansSerif" SIZE="13"/>
</node>
<node ID="ID_formula" TEXT="6 CO2 + 6 H2O + light  &#8594;  C6H12O6 + 6 O2" COLOR="#1b2631" BACKGROUND_COLOR="#eafaf1" STYLE="bubble">
<font NAME="Monospaced" SIZE="15" BOLD="true"/>
<richcontent TYPE="NOTE"><html><head/><body><p>Carbon dioxide and water, with the energy of light, become glucose and oxygen.</p></body></html></richcontent>
</node>
</node>
<node ID="ID_where" TEXT="Where it happens" POSITION="right" COLOR="#1f618d">
<font NAME="Serif" SIZE="18" BOLD="true"/>
<edge COLOR="#3498db" WIDTH="4"/>
<node ID="ID_chloroplast" TEXT="Chloroplast" BACKGROUND_COLOR="#fcf3cf">
<font NAME="SansSerif" SIZE="14" BOLD="true"/>
<cloud COLOR="#ebf5fb"/>
<node ID="ID_thylakoid" TEXT="Thylakoids: stacks of membranes with chlorophyll"/>
<node ID="ID_stroma" TEXT="Stroma: the fluid around them"/>
</node>
<node TEXT="Chlorophyll absorbs red and blue light, reflects green">
<icon BUILTIN="idea"/>
</node>
</node>
<node ID="ID_stages" TEXT="The two stages" POSITION="right" COLOR="#7d3c98">
<font NAME="Serif" SIZE="18" BOLD="true"/>
<edge STYLE="horizontal" COLOR="#8e44ad" WIDTH="4"/>
<node ID="ID_light" TEXT="1. Light reactions" BACKGROUND_COLOR="#f4ecf7">
<font NAME="SansSerif" SIZE="14" BOLD="true"/>
<node TEXT="In the thylakoids"/>
<node TEXT="Light splits water: oxygen is released"/>
<node ID="ID_atp" TEXT="Makes ATP and NADPH (energy carriers)">
<arrowlink COLOR="#8e44ad" DESTINATION="ID_fix" ENDARROW="Default" ID="Arrow_ID_atp_fix" MIDDLE_LABEL="powers" STARTARROW="None" STARTINCLINATION="60;0;" ENDINCLINATION="60;0;"/>
</node>
</node>
<node ID="ID_calvin" TEXT="2. Calvin cycle" BACKGROUND_COLOR="#f4ecf7">
<font NAME="SansSerif" SIZE="14" BOLD="true"/>
<node TEXT="In the stroma"/>
<node ID="ID_fix" TEXT="Fixes CO2 into sugar"/>
<node TEXT="Does not need light directly"/>
</node>
</node>
<node ID="ID_terms" TEXT="Key terms" POSITION="left" COLOR="#b9770e">
<font NAME="Serif" SIZE="18" BOLD="true"/>
<edge COLOR="#f39c12" WIDTH="4"/>
<node TEXT="Autotroph: makes its own food" BACKGROUND_COLOR="#fef5e7">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
</node>
<node TEXT="Stomata: pores that let CO2 in" BACKGROUND_COLOR="#fef5e7">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
</node>
<node TEXT="ATP: the cell's energy currency" BACKGROUND_COLOR="#fef5e7">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
</node>
</node>
<node ID="ID_quiz" TEXT="Quiz yourself" POSITION="left" COLOR="#c0392b">
<font NAME="Serif" SIZE="18" BOLD="true"/>
<edge COLOR="#e74c3c" WIDTH="4"/>
<richcontent TYPE="NOTE"><html><head/><body><p>Each answer is folded under its question. Answer in your head, then click the small circle to check.</p></body></html></richcontent>
<node TEXT="Which gas do plants release?" FOLDED="true">
<icon BUILTIN="help"/>
<node TEXT="Oxygen, from splitting water" COLOR="#1e8449">
<font NAME="SansSerif" SIZE="12" ITALIC="true"/>
</node>
</node>
<node TEXT="Why are leaves green?" FOLDED="true">
<icon BUILTIN="help"/>
<node TEXT="Chlorophyll reflects green light" COLOR="#1e8449">
<font NAME="SansSerif" SIZE="12" ITALIC="true"/>
</node>
</node>
<node TEXT="Where does the Calvin cycle take place?" FOLDED="true">
<icon BUILTIN="help"/>
<node TEXT="In the stroma of the chloroplast" COLOR="#1e8449">
<font NAME="SansSerif" SIZE="12" ITALIC="true"/>
</node>
</node>
</node>
<node ID="ID_plan" TEXT="Revision plan" POSITION="left" COLOR="#2e4053">
<font NAME="Serif" SIZE="18" BOLD="true"/>
<edge COLOR="#5d6d7e" WIDTH="2"/>
<node TEXT="Read chapter 7 again">
<attribute NAME="Status" VALUE="done"/>
<attribute NAME="Due" VALUE="2026-12-01"/>
</node>
<node TEXT="Draw the chloroplast from memory">
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2026-12-03"/>
</node>
<node TEXT="Do the quiz without looking">
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2026-12-07"/>
</node>
<node TEXT="Test on photosynthesis" COLOR="#c0392b">
<font NAME="SansSerif" SIZE="13" BOLD="true"/>
<icon BUILTIN="messagebox_warning"/>
<attribute NAME="Status" VALUE="to do"/>
<attribute NAME="Due" VALUE="2026-12-10"/>
</node>
</node>
<node ID="ID_try" TEXT="Try this" POSITION="left" COLOR="#555555" BACKGROUND_COLOR="#fcf3cf" STYLE="bubble">
<font NAME="SansSerif" SIZE="14" BOLD="true"/>
<edge COLOR="#d4ac0d" WIDTH="2"/>
<node TEXT="Check an answer: click the small circle at the end of a question"/>
<node TEXT="Hide all answers again: select &quot;Quiz yourself&quot;, then Navigate &gt; (Un)fold Children"/>
<node TEXT="See your revision plan by date: side bar (View menu) &gt; Tasks; tick a task when it is done"/>
<node TEXT="Highlight a key term: right-click it (Mac: two-finger click) &gt; Format &gt; Node Background Color..."/>
<node TEXT="Show what leads to what: right-click a node &gt; Connect to..., then click the other node"/>
</node>
</node>
</map>
