<map version="1.0.1">
<!-- Example map: brainstorming. Ideas grouped in coloured branches, marked with icons, related with labelled connectors. -->
<node ID="ID_root" TEXT="A café for students" COLOR="#ffffff" BACKGROUND_COLOR="#5b2c83" STYLE="bubble">
<font NAME="SansSerif" SIZE="24" BOLD="true"/>
<richcontent TYPE="NOTE"><html><head/><body><p>A brainstorming session: write every idea down first, sort later. Each branch collects one kind of idea; icons mark good ideas, open questions and risks; connectors show how ideas depend on each other.</p></body></html></richcontent>
<node ID="ID_location" TEXT="Location" POSITION="right" COLOR="#ffffff" BACKGROUND_COLOR="#e07b39" STYLE="bubble">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#e07b39" WIDTH="4"/>
<node ID="ID_uni" TEXT="Near the university">
<icon BUILTIN="idea"/>
</node>
<node ID="ID_bookshop" TEXT="Old bookshop on Via Roma" BACKGROUND_COLOR="#fdebd0">
<font NAME="SansSerif" SIZE="14" BOLD="true"/>
<icon BUILTIN="yes"/>
<richcontent TYPE="NOTE"><html><head/><body><p>Empty since spring, 120 m&#178;, five minutes from the library. Favourite so far.</p></body></html></richcontent>
</node>
<node ID="ID_rent" TEXT="Rent downtown is high" COLOR="#b03a2e">
<icon BUILTIN="messagebox_warning"/>
</node>
</node>
<node ID="ID_menu" TEXT="Menu" POSITION="right" COLOR="#ffffff" BACKGROUND_COLOR="#2e86c1" STYLE="bubble">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#2e86c1" WIDTH="4"/>
<node ID="ID_coffee" TEXT="Coffee and tea"/>
<node ID="ID_lunch" TEXT="Cheap lunch of the day">
<icon BUILTIN="idea"/>
</node>
<node ID="ID_vegan" TEXT="Vegan options" COLOR="#1e8449"/>
<node ID="ID_snacks" TEXT="Study snacks"/>
</node>
<node ID="ID_atmosphere" TEXT="Atmosphere" POSITION="right" COLOR="#ffffff" BACKGROUND_COLOR="#17a589" STYLE="bubble">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#17a589" WIDTH="4"/>
<cloud COLOR="#e8f8f5"/>
<node ID="ID_quiet" TEXT="Quiet study corner" BACKGROUND_COLOR="#d1f2eb">
<font NAME="SansSerif" SIZE="14" BOLD="true"/>
<icon BUILTIN="yes"/>
</node>
<node ID="ID_sockets" TEXT="Power sockets everywhere">
<arrowlink COLOR="#17a589" DESTINATION="ID_quiet" ENDARROW="Default" ID="Arrow_ID_sockets_quiet" MIDDLE_LABEL="makes it work" STARTARROW="None" STARTINCLINATION="80;0;" ENDINCLINATION="80;0;"/>
</node>
<node ID="ID_games" TEXT="Board game evenings">
<arrowlink COLOR="#cc3333" DESTINATION="ID_quiet" ENDARROW="Default" ID="Arrow_ID_games_quiet" MIDDLE_LABEL="too noisy for" STARTARROW="None" STARTINCLINATION="230;0;" ENDINCLINATION="230;0;"/>
</node>
<node ID="ID_wifi" TEXT="Fast Wi-Fi"/>
</node>
<node ID="ID_marketing" TEXT="Marketing" POSITION="left" COLOR="#ffffff" BACKGROUND_COLOR="#c0392b" STYLE="bubble">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#c0392b" WIDTH="4"/>
<node ID="ID_card" TEXT="Discount with the student card">
<icon BUILTIN="idea"/>
<arrowlink COLOR="#7d3c98" DESTINATION="ID_budget" ENDARROW="Default" ID="Arrow_ID_card_budget" MIDDLE_LABEL="costs about 6000/year" SHAPE="LINEAR_PATH" STARTARROW="None" STARTINCLINATION="75;0;" ENDINCLINATION="75;0;"/>
</node>
<node ID="ID_social" TEXT="Instagram and TikTok"/>
<node ID="ID_flyers" TEXT="Flyers at the library"/>
</node>
<node ID="ID_money" TEXT="Money" POSITION="left" COLOR="#ffffff" BACKGROUND_COLOR="#7d3c98" STYLE="bubble">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#7d3c98" WIDTH="4"/>
<node ID="ID_budget" TEXT="Budget: 40 000 EUR" BACKGROUND_COLOR="#ebdef0">
<font NAME="Monospaced" SIZE="14" BOLD="true"/>
</node>
<node ID="ID_crowd" TEXT="Crowdfunding?">
<icon BUILTIN="help"/>
</node>
<node ID="ID_loan" TEXT="Small business loan">
<icon BUILTIN="help"/>
</node>
</node>
<node ID="ID_parked" TEXT="Parked ideas" POSITION="left" FOLDED="true" COLOR="#7f8c8d">
<font NAME="SansSerif" SIZE="14" ITALIC="true"/>
<edge COLOR="#bdc3c7"/>
<richcontent TYPE="NOTE"><html><head/><body><p>Good ideas that do not fit now. Folded so they do not distract; click the small circle to open the branch.</p></body></html></richcontent>
<node TEXT="Live music on Fridays" COLOR="#7f8c8d">
<font NAME="SansSerif" SIZE="12" ITALIC="true"/>
</node>
<node TEXT="Delivery to the dorms" COLOR="#7f8c8d">
<font NAME="SansSerif" SIZE="12" ITALIC="true"/>
</node>
<node TEXT="Second-hand book exchange" COLOR="#7f8c8d">
<font NAME="SansSerif" SIZE="12" ITALIC="true"/>
</node>
</node>
<node ID="ID_next" TEXT="Next steps" POSITION="left" COLOR="#1e8449">
<font NAME="SansSerif" SIZE="16" BOLD="true"/>
<edge COLOR="#1e8449" WIDTH="2"/>
<node TEXT="Visit the bookshop">
<icon BUILTIN="full-1"/>
</node>
<node TEXT="Ask the bank about a loan">
<icon BUILTIN="full-2"/>
</node>
<node TEXT="Survey 50 students">
<icon BUILTIN="full-3"/>
</node>
</node>
<node ID="ID_try" TEXT="Try this" POSITION="right" COLOR="#555555" BACKGROUND_COLOR="#fcf3cf" STYLE="bubble">
<font NAME="SansSerif" SIZE="14" BOLD="true"/>
<edge COLOR="#d4ac0d" WIDTH="2"/>
<node TEXT="Add an idea: select a branch, then Insert &gt; New Child Node"/>
<node TEXT="Move an idea to another branch: drag it onto that branch"/>
<node TEXT="Place an idea somewhere else: drag it onto empty space"/>
<node TEXT="Relate two ideas: right-click an idea (Mac: two-finger click) &gt; Connect to..., then click the other idea"/>
<node TEXT="Write on a connector: double-click it"/>
<node TEXT="Mark an idea: Insert &gt; Icons (light bulb, question mark, warning...)"/>
<node TEXT="Change colours and fonts: Format menu, or right-click a node &gt; Format"/>
</node>
</node>
</map>
