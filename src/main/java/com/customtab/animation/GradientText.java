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

    /**
     * Cyclic gradient: colours every character from a closed loop of stops and shifts the loop by
     * {@code offset} characters.
     *
     * <p>Why per character and not {@code <gradient:>}: the tag only interpolates between two fixed
     * stops, so rotating the stop pair gives a handful of discrete states and a very short text
     * never appears to move at all. Colouring character by character and sweeping the offset makes
     * the gradient slide smoothly at any text length.
     *
     * <p>Escaping: the text is plain by contract (TYPEWRITER/GRADIENT/PULSE texts are single-line
     * labels), so {@code <} and {@code \} are escaped per character while colouring a run.
     * Surrogate pairs are kept in one run so emoji stay intact.
     *
     * @param text   plain text
     * @param stops  two or more colours, treated as a loop
     * @param offset shift in characters; wraps around the text length
     */
    public static String cyclic(String text, List<String> stops, int offset) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(stops, "stops");
        if (stops.size() < 2) {
            throw new IllegalArgumentException("gradient needs at least two stops");
        }
        if (text.isEmpty()) {
            return "";
        }
        int length = text.length();
        int size = stops.size();
        int shift = Math.floorMod(offset, length);
        StringBuilder out = new StringBuilder(length * 8);
        String open = null;
        for (int i = 0; i < length; ) {
            int width = Character.isHighSurrogate(text.charAt(i)) && i + 1 < length
                    && Character.isLowSurrogate(text.charAt(i + 1)) ? 2 : 1;
            double phase = (double) Math.floorMod(i + shift, length) / length;
            double segment = phase * size;
            int index = (int) Math.floor(segment);
            double fraction = segment - index;
            String hex = mix(stops.get(Math.floorMod(index, size)),
                    stops.get(Math.floorMod(index + 1, size)), fraction);
            if (!hex.equals(open)) {
                if (open != null) {
                    out.append("</color>");
                }
                out.append("<color:").append(hex).append('>');
                open = hex;
            }
            String slice = text.substring(i, i + width);
            out.append(slice.replace("\\", "\\\\").replace("<", "\\<"));
            i += width;
        }
        if (open != null) {
            out.append("</color>");
        }
        return out.toString();
    }

    /** Linear interpolation between two {@code #RRGGBB} colours. */
    static String mix(String from, String to, double fraction) {
        int a = Integer.parseInt(normalizeHex(from).substring(1), 16);
        int b = Integer.parseInt(normalizeHex(to).substring(1), 16);
        int red = interpolate((a >> 16) & 0xFF, (b >> 16) & 0xFF, fraction);
        int green = interpolate((a >> 8) & 0xFF, (b >> 8) & 0xFF, fraction);
        int blue = interpolate(a & 0xFF, b & 0xFF, fraction);
        return String.format(java.util.Locale.ROOT, "#%02X%02X%02X", red, green, blue);
    }

    private static int interpolate(int from, int to, double fraction) {
        int value = (int) Math.round(from + (to - from) * fraction);
        return Math.max(0, Math.min(255, value));
    }
}
