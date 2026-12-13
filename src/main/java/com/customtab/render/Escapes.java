package com.customtab.render;

/**
 * Escaping helpers for the boundary between configuration text and player-provided values.
 *
 * <p>Two different escapes are needed:
 * <ul>
 *   <li>{@link #escapeMarkup} - for resolved <em>values</em>: keeps player text from being
 *       interpreted as MiniMessage tags;</li>
 *   <li>{@link #escapeLiteral} - for literal text that must be shown exactly as written.</li>
 * </ul>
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
