package view;

import java.awt.Color;
import java.awt.Font;

/**
 * Shared design tokens for the Ilam Tea Leaf Collection Ledger interface.
 * Keeping colours, fonts and spacing here prevents views from drifting apart
 * and makes the visual system easy to explain and adjust.
 */
public final class UiTheme {
    // Core tea palette.
    public static final Color PRIMARY = new Color(0x194F32);
    public static final Color SECONDARY = new Color(0x286B43);
    public static final Color BACKGROUND = new Color(0xEEF4E8);
    public static final Color SURFACE = Color.WHITE;
    public static final Color TEXT = new Color(0x263238);
    public static final Color MUTED = new Color(0x657365);
    public static final Color BORDER = new Color(0xDCE5D9);
    public static final Color BORDER_STRONG = new Color(0xC3D3C0);
    public static final Color PALE_TEXT = new Color(0xDCEBDD);

    // Status colours (subtle backgrounds with readable dark foregrounds).
    public static final Color PENDING_BG = new Color(0xFFF3D6);
    public static final Color PENDING_FG = new Color(0x8A5A00);
    public static final Color PAID_BG = new Color(0xE3F1E6);
    public static final Color PAID_FG = new Color(0x194F32);

    // Destructive / secondary button states.
    public static final Color DANGER_BG = new Color(0xFBE9E9);
    public static final Color DANGER_HOVER = new Color(0xF5DADA);
    public static final Color DANGER_PRESSED = new Color(0xEFCACA);
    public static final Color DANGER_FG = new Color(0x8E2424);
    public static final Color DANGER_BORDER = new Color(0xEBC4C4);

    // Surfaces, navigation and tables.
    public static final Color SIDEBAR_BG = new Color(0x194F32);
    public static final Color SIDEBAR_HOVER = new Color(0x235B3B);
    public static final Color SIDEBAR_PRESSED = new Color(0x0F3320);
    public static final Color SIDEBAR_ACTIVE = new Color(0x286B43);
    public static final Color SIDEBAR_TEXT = new Color(0xE6F0E3);
    public static final Color SIDEBAR_MUTED = new Color(0xB7CDB7);
    public static final Color ROW_ALT = new Color(0xF5F9F2);
    public static final Color SELECTION_BG = new Color(0x286B43);
    public static final Color SELECTION_FG = Color.WHITE;
    public static final Color TABLE_HEADER_BG = new Color(0x194F32);
    public static final Color TABLE_HEADER_FG = Color.WHITE;

    // Standard system font family; reliable on macOS and Windows.
    public static final String FONT_FAMILY = "Dialog";
    public static final Font BRAND = new Font(FONT_FAMILY, Font.BOLD, 15);
    public static final Font TITLE = new Font(FONT_FAMILY, Font.BOLD, 24);
    public static final Font SECTION = new Font(FONT_FAMILY, Font.BOLD, 17);
    public static final Font CARD_VALUE = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font HERO_TITLE = new Font(FONT_FAMILY, Font.BOLD, 26);

    // Consistent spacing and sizing tokens.
    public static final int SPACE_8 = 8;
    public static final int SPACE_12 = 12;
    public static final int SPACE_16 = 16;
    public static final int SPACE_20 = 20;
    public static final int SPACE_24 = 24;
    public static final int PAGE_MARGIN = 24;
    public static final int SIDEBAR_WIDTH = 210;
    public static final int TABLE_ROW_HEIGHT = 32;
    public static final int TABLE_HEADER_HEIGHT = 36;

    private UiTheme() { }
}
