package com.example.messenger.ui.theme;


/**
 * Aether "Slate &amp; Amber" color palette constants.
 * All values are ARGB int (0xAARRGGBB).
 */
public final class AetherColors {
    private AetherColors() {}

    // Surfaces
    public static final int SURFACE_PRIMARY   = 0xFF0F1923; // deep ink navy
    public static final int SURFACE_SECONDARY = 0xFF1A2735; // cards, sheets
    public static final int SURFACE_TERTIARY  = 0xFF243447; // input fields

    // Accents
    public static final int ACCENT_PRIMARY    = 0xFFD4A853; // warm antique gold
    public static final int ACCENT_SECONDARY  = 0xFFE8C474; // pressed gold

    // Text
    public static final int TEXT_PRIMARY      = 0xFFECF0F4; // off-white
    public static final int TEXT_SECONDARY    = 0xFF8899AA; // muted steel
    public static final int TEXT_TERTIARY     = 0xFF5C6F82; // timestamps

    // Message cards
    public static final int SENT_MESSAGE_BG     = 0xFF1E3A50; // dark teal-navy
    public static final int RECEIVED_MESSAGE_BG = 0xFF1A2735; // matches surface_secondary

    // Semantic
    public static final int ERROR   = 0xFFE05C5C;
    public static final int SUCCESS = 0xFF4CAF7D;

    // Dividers & borders
    public static final int DIVIDER = 0xFF2A3D52;

    // Status indicators
    public static final int STATUS_ONLINE  = 0xFF4CAF7D;
    public static final int STATUS_OFFLINE = 0xFF5C6F82;
}

