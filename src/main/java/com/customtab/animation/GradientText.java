package com.customtab.animation;

import java.util.List;
import java.util.Objects;

/**
 * Builds MiniMessage markup for computed animations.
 *
 * <p>Pure string building: the output is markup that the normal render pipeline parses once. No
 * Adventure import here, which keeps this testable without a server and without mocking.
 */
public final class GradientText {

    private GradientText() {
    }

    /** Validates {@code #RRGGBB} and returns it unchanged (normalising case). */
    public static String normalizeHex(String color) {
        Objects.requireNonNull(color, "color");
        if (!color.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("color must be #RRGGBB, got '" + color + "'");
        }
        return color.toUpperCase(java.util.Locale.ROOT);
    }

    /**
     * Gradient markup for the text with a rotating stop list.
     *
     * <p>{@code <gradient:a:b>text</gradient>} colours the text across the stops; rotating the stop
     * list per frame makes the gradient appear to slide without rebuilding colour per character.
     *
     * @param text   plain text (MiniMessage tags in it are escaped by the caller)
     * @param stops  validated colours, two or more
     * @param offset frame offset into the stop list
     */
    public static String gradient(String text, List<String> stops, int offset) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(stops, "stops");
        if (stops.size() < 2) {
            throw new IllegalArgumentException("gradient needs at least two stops");
        }
        if (text.isEmpty()) {
            return "";
        }
        int size = stops.size();
        int shift = Math.floorMod(offset, size);
        String from = stops.get(shift);
        String to = stops.get((shift + 1) % size);
        return "<gradient:" + from + ":" + to + ">" + text + "</gradient>";
    }

    /** Solid colour markup for one frame of a pulse or typewriter. */
    public static String solid(String text, String color) {
        Objects.requireNonNull(text, "text");
        String hex = normalizeHex(color);
        return text.isEmpty() ? "" : "<color:" + hex + ">" + text + "</color>";
    }

    /** Escapes markup-significant characters of literal text. */
    public static String literal(String text) {
        return text.replace("\\", "\\\\").replace("<", "\\<");
    }
}
