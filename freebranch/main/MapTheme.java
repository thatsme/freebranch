/*FreeBranch - mind mapping software based on FreeMind
 *
 *This program is free software; you can redistribute it and/or
 *modify it under the terms of the GNU General Public License
 *as published by the Free Software Foundation; either version 2
 *of the License, or (at your option) any later version.
 *
 *This program is distributed in the hope that it will be useful,
 *but WITHOUT ANY WARRANTY; without even the implied warranty of
 *MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *GNU General Public License for more details.
 *
 *You should have received a copy of the GNU General Public License
 *along with this program; if not, write to the Free Software
 *Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 */
package freebranch.main;

import java.awt.Color;
import java.awt.Font;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import freebranch.modes.MindMap;
import freebranch.modes.MindMapNode;
import freebranch.modes.attributes.MapSettings;

/**
 * The look of a map: colors of the branches, the root, bubbles or
 * underlines per level, fonts, edge widths and style, background. A theme
 * only gives defaults: colors, fonts and styles set on a node win.
 *
 * The theme is a map setting ("map:theme" on the root), so it is saved
 * with the map, undone like other changes and exchanged in shared maps.
 * A map without one uses the look chosen in the preferences (modern or
 * classic).
 */
public final class MapTheme {

	/** Map setting holding the theme's id. */
	public static final String SETTING = "theme";

	public static final MapTheme MODERN = new MapTheme("modern")
			.palette(0x2563EB, 0xDC2626, 0x16A34A, 0xD97706, 0x7C3AED, 0x0891B2,
					0xDB2777, 0x65A30D)
			.darkPalette(0x60A5FA, 0xF87171, 0x4ADE80, 0xFBBF24, 0xA78BFA,
					0x22D3EE, 0xF472B6, 0xA3E635)
			.root(0x1F2937, 0xFFFFFF, 0xE5E7EB, 0x111827);

	/** FreeBranch's original rendering. */
	public static final MapTheme CLASSIC = new MapTheme("classic");

	public static final MapTheme BOLD = new MapTheme("bold")
			.palette(0x2563EB, 0xDC2626, 0x16A34A, 0xD97706, 0x7C3AED, 0x0891B2,
					0xDB2777, 0x65A30D)
			.darkPalette(0x3B82F6, 0xEF4444, 0x22C55E, 0xF59E0B, 0x8B5CF6,
					0x06B6D4, 0xEC4899, 0x84CC16)
			.root(0x4C1D95, 0xFFFFFF, 0x7C3AED, 0xFFFFFF)
			.rootFont(null, 24, true).levelOne(MindMapNode.STYLE_BUBBLE, true)
			.levelOneFont(null, 16, true).widths(4.5f, 2.5f, 1.6f);

	public static final MapTheme NOTEBOOK = new MapTheme("notebook")
			.palette(0x1D4E89, 0x9B2226, 0x2D6A4F, 0xB5651D, 0x5E548E, 0x0F766E)
			.root(0x3B3A36, 0xFBF8EF, 0x3B3A36, 0xFBF8EF)
			.background(0xFBF8EF, 0x3B3A36).rootFont("Serif", 26, true)
			.levelOneFont("Serif", 18, true).widths(2.4f, 1.6f, 1.2f);

	public static final MapTheme BLUEPRINT = new MapTheme("blueprint")
			.palette(0x7DD3FC, 0xFDE68A, 0x86EFAC, 0xFCA5A5, 0xC4B5FD, 0xA5F3FC)
			.root(0xE0ECFF, 0x0B2545, 0xE0ECFF, 0x0B2545)
			.background(0x0B2545, 0xE0ECFF).rootFont("Monospaced", 22, true)
			.levelOneFont("Monospaced", 15, true)
			.edgeStyle("horizontal").widths(2.2f, 1.6f, 1.2f);

	public static final MapTheme PASTEL = new MapTheme("pastel")
			.palette(0xF4A3A3, 0xA3C4F4, 0xA8D99A, 0xF2C46D, 0xCDB4F6, 0x8FD6D1,
					0xF2A7CF)
			.root(0xFDE2E4, 0x5B4B5A, 0x6D5A6B, 0xFDE2E4)
			.text(0x4A4453).rootFont(null, 20, true)
			.levelOne(MindMapNode.STYLE_BUBBLE, false)
			.deeper(MindMapNode.STYLE_BUBBLE).bubbleTint(0.35f)
			.levelOneFont(null, 15, true).widths(3.0f, 2.0f, 1.4f);

	private static final List<MapTheme> ALL = Collections.unmodifiableList(Arrays
			.asList(MODERN, CLASSIC, BOLD, NOTEBOOK, BLUEPRINT, PASTEL));

	private final String mId;
	private Color[] mPalette;
	private Color[] mDarkPalette;
	private Color mRootFill, mRootText, mDarkRootFill, mDarkRootText;
	private Color mBackground, mText;
	private String mLevelOneStyle, mDeeperStyle, mEdgeStyle;
	private boolean mSolidLevelOne;
	private float mBubbleTint = 0.12f;
	private String mRootFamily, mLevelOneFamily;
	private int mRootSize, mLevelOneSize;
	private boolean mRootBold, mLevelOneBold;
	private float[] mWidths = { 3.2f, 2.0f, 1.4f };

	private MapTheme(String pId) {
		mId = pId;
	}

	/** All themes, in menu order. */
	public static List<MapTheme> all() {
		return ALL;
	}

	/** The theme with this id, or null. */
	public static MapTheme byId(String pId) {
		for (MapTheme theme : ALL) {
			if (theme.mId.equals(pId)) {
				return theme;
			}
		}
		return null;
	}

	/** The theme of a map (its setting, else the preference). */
	public static MapTheme of(MindMap pMap) {
		if (pMap != null) {
			MapTheme theme = byId(MapSettings.get(pMap, SETTING));
			if (theme != null) {
				return theme;
			}
		}
		return MapStyle.isModern() ? MODERN : CLASSIC;
	}

	/** The theme of the map the node belongs to. */
	public static MapTheme of(MindMapNode pNode) {
		return of(pNode == null ? null : pNode.getMap());
	}

	public String getId() {
		return mId;
	}

	/** False for the classic FreeBranch rendering. */
	public boolean isModern() {
		return this != CLASSIC;
	}

	// ------------------------------------------------------------ colors

	/** Edge color of the main branch with the given index below the root. */
	public Color branchColor(int pIndex) {
		Color[] palette = MapStyle.isDark() && mDarkPalette != null
				&& mBackground == null ? mDarkPalette : mPalette;
		if (palette == null) {
			palette = MODERN.mPalette;
		}
		return palette[Math.abs(pIndex) % palette.length];
	}

	/** True when the theme draws on a dark background. */
	public boolean isDark() {
		return mBackground != null ? luminance(mBackground) < 0.5d : MapStyle
				.isDark();
	}

	public Color rootFill() {
		boolean dark = mBackground == null && MapStyle.isDark();
		Color c = dark ? mDarkRootFill : mRootFill;
		return c != null ? c : MapStyle.rootFill();
	}

	public Color rootText() {
		boolean dark = mBackground == null && MapStyle.isDark();
		Color c = dark ? mDarkRootText : mRootText;
		return c != null ? c : MapStyle.rootText();
	}

	/** The map background of the theme, or null for the standard one. */
	public Color background() {
		return mBackground;
	}

	/**
	 * The default text color of nodes, or null for the standard one. A theme
	 * without its own background gives no text color on dark look and feels.
	 */
	public Color text() {
		if (mText == null || (mBackground == null && MapStyle.isDark())) {
			return null;
		}
		return mText;
	}

	/** Share of the branch color in the fill of a bubble (0..1). */
	public float bubbleTint() {
		return isDark() ? Math.max(mBubbleTint, 0.22f) : mBubbleTint;
	}

	/** True when bubbles of the main branches are filled with their color. */
	public boolean isSolidLevelOne() {
		return mSolidLevelOne;
	}

	// ------------------------------------------------------------ shapes

	/** The node style (fork, bubble) for a level, or null for the default. */
	public String nodeStyle(int pLevel) {
		if (pLevel == 1) {
			return mLevelOneStyle;
		}
		return pLevel > 1 ? mDeeperStyle : null;
	}

	/** The edge style for the whole map, or null for the default. */
	public String edgeStyle() {
		return mEdgeStyle;
	}

	/** Stroke width (unzoomed) of a default edge ending at the given level. */
	public float edgeWidth(int pTargetLevel) {
		if (pTargetLevel <= 1) {
			return mWidths[0];
		}
		return pTargetLevel == 2 ? mWidths[1] : mWidths[2];
	}

	/** The font of a node of the given level, from the default font. */
	public Font font(int pLevel, Font pDefault) {
		if (pDefault == null) {
			return null;
		}
		if (pLevel == 0 && (mRootSize > 0 || mRootFamily != null)) {
			return derive(pDefault, mRootFamily, mRootSize, mRootBold);
		}
		if (pLevel == 1 && (mLevelOneSize > 0 || mLevelOneFamily != null)) {
			return derive(pDefault, mLevelOneFamily, mLevelOneSize,
					mLevelOneBold);
		}
		return pDefault;
	}

	private static Font derive(Font pDefault, String pFamily, int pSize,
			boolean pBold) {
		String family = pFamily != null ? pFamily : pDefault.getFamily();
		int size = pSize > 0 ? pSize : pDefault.getSize();
		return new Font(family, pBold ? Font.BOLD : Font.PLAIN, size);
	}

	// ------------------------------------------------------------ builders

	private static Color[] colors(int... pRgb) {
		Color[] result = new Color[pRgb.length];
		for (int i = 0; i < pRgb.length; i++) {
			result[i] = new Color(pRgb[i]);
		}
		return result;
	}

	private MapTheme palette(int... pRgb) {
		mPalette = colors(pRgb);
		return this;
	}

	private MapTheme darkPalette(int... pRgb) {
		mDarkPalette = colors(pRgb);
		return this;
	}

	private MapTheme root(int pFill, int pText, int pDarkFill, int pDarkText) {
		mRootFill = new Color(pFill);
		mRootText = new Color(pText);
		mDarkRootFill = new Color(pDarkFill);
		mDarkRootText = new Color(pDarkText);
		return this;
	}

	private MapTheme background(int pBackground, int pText) {
		mBackground = new Color(pBackground);
		mText = new Color(pText);
		return this;
	}

	private MapTheme text(int pText) {
		mText = new Color(pText);
		return this;
	}

	private MapTheme levelOne(String pStyle, boolean pSolid) {
		mLevelOneStyle = pStyle;
		mSolidLevelOne = pSolid;
		return this;
	}

	private MapTheme deeper(String pStyle) {
		mDeeperStyle = pStyle;
		return this;
	}

	private MapTheme edgeStyle(String pStyle) {
		mEdgeStyle = pStyle;
		return this;
	}

	private MapTheme bubbleTint(float pTint) {
		mBubbleTint = pTint;
		return this;
	}

	private MapTheme rootFont(String pFamily, int pSize, boolean pBold) {
		mRootFamily = pFamily;
		mRootSize = pSize;
		mRootBold = pBold;
		return this;
	}

	private MapTheme levelOneFont(String pFamily, int pSize, boolean pBold) {
		mLevelOneFamily = pFamily;
		mLevelOneSize = pSize;
		mLevelOneBold = pBold;
		return this;
	}

	private MapTheme widths(float pLevelOne, float pLevelTwo, float pDeeper) {
		mWidths = new float[] { pLevelOne, pLevelTwo, pDeeper };
		return this;
	}

	private static double luminance(Color c) {
		return (0.299d * c.getRed() + 0.587d * c.getGreen() + 0.114d * c
				.getBlue()) / 255d;
	}
}
