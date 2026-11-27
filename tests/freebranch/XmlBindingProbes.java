package tests.freebranch;

/**
 * Hand-written XML for {@link XmlBindingTests}: input the binding has to
 * accept or refuse as JiBX did (unknown attributes, element order,
 * whitespace, entities, values in other notations, ...).
 */
public final class XmlBindingProbes {

	/** label, XML */
	public static final String[][] PROBES = {
			{ "unknown attribute", "<bold_node_action node='n' bold='true' extra='x'/>" },
			{ "unknown child", "<bold_node_action node='n' bold='true'><foo/></bold_node_action>" },
			{ "unknown root", "<foo/>" },
			{ "bool 1", "<bold_node_action node='n' bold='1'/>" },
			{ "bool yes", "<bold_node_action node='n' bold='yes'/>" },
			{ "missing required attr", "<bold_node_action bold='true'/>" },
			{ "int spaces", "<font_size_node_action node='n' size=' 12 '/>" },
			{ "window int spaces", "<window_configuration_storage x=' 5 ' y='1' width='2' height='3'/>" },
			{ "bad int", "<window_configuration_storage x='a' y='1' width='2' height='3'/>" },
			{ "text whitespace", "<edit_node_action node='n'>\n  <text>  hi  </text>\n</edit_node_action>" },
			{ "text with child", "<edit_node_action node='n'><text>a<b/>c</text></edit_node_action>" },
			{ "text entity/CDATA", "<edit_node_action node='n'><text>a&amp;<![CDATA[<x>]]>&#10;z</text></edit_node_action>" },
			{ "attr newline literal", "<edit_node_action node='a\nb\tc'/>" },
			{ "bad escape", "<edit_node_action node='a\\qb'/>" },
			{ "missing required element", "<set_attribute_value_elementary_action node='n'/>" },
			{ "choice any order", "<compound_action><cut_node_action node='a'/><select_node_action node='b'/><cut_node_action node='c'/></compound_action>" },
			{ "ordered list out of order", "<map_window_configuration_storage x='1' y='1' width='1' height='1'><map_location_storage zoom='1'/><table_column_setting column_name='c' column_width='3'/></map_window_configuration_storage>" },
			{ "structure field out of order", "<pattern name='p'><pattern_edge_color value='#000'/><pattern_node_color value='#fff'/></pattern>" },
			{ "duplicate structure", "<pattern name='p'><pattern_node_color value='#fff'/><pattern_node_color value='#000'/></pattern>" },
			{ "comment and declaration", "<?xml version='1.0'?><!-- c --><bold_node_action node='n' bold='true'><!--x--></bold_node_action>" },
			{ "namespaced attribute", "<bold_node_action xmlns:q='urn:q' q:z='1' node='n' bold='true'/>" },
			{ "double notations", "<map_location_storage cursor_longitude='1e3' cursor_latitude='INF' zoom='2'/>" },
			{ "missing base attribute", "<plugin_action label='x'/>" },
			{ "text content", "<result_base lat='1' lon='2' osm_id='3' osm_type='w' place_id='4'>  hello  </result_base>" },
			{ "nested menus", "<menu_structure><menu_category name='a'><menu_category name='b'><menu_action field='f'/><menu_separator/></menu_category><menu_submenu name='s' name_ref='r'/></menu_category></menu_structure>" },
			{ "doctype refused", "<!DOCTYPE bold_node_action [<!ENTITY x 'y'>]><bold_node_action node='&x;' bold='true'/>" }, };

	private XmlBindingProbes() {
	}
}
