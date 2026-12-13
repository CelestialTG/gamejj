package com.customtab.render;

/**
 * Escaping helper for the boundary between configuration text and player-provided values.
 *
 * <p>Resolved values (player names, world names, PAPI output) are escaped before they are spliced
 * into the markup, so player text can never be interpreted as MiniMessage tags.
 */
public final class Escapes {

    private Escapes() {
    }

    /** Escapes MiniMessage tag characters in a resolved value so it renders as plain text. */
    public static String escapeMarkup(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("<", "\\<");
    }
}
