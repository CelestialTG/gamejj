package com.customtab.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Renders compiled templates into a final MiniMessage markup string.
 *
 * <p>Pipeline for one line: every placeholder and image is replaced by a private-use marker
 * ({@code start, slot, end}) -> template markup is assembled -> each resolved value is escaped for
 * MiniMessage -> values are spliced back by slot number.
 *
 * <p>Why this shape: player-provided text (names, world names, PAPI output) is escaped before it is
 * spliced in, so it can never be interpreted as markup. The caller then parses the resulting
 * markup exactly once into a component. The markup string doubles as the diff key: identical
 * markup means no packet should be sent.
 */
public final class TemplateRenderer {

    static final char MARK_START = '\uF150';
    static final char MARK_END = '\uF151';

    private TemplateRenderer() {
    }

    /** Renders lines into one markup string with {@code \n} separators. */
    public static String render(List<LineTemplate> lines, PlaceholderResolver context,
                                Function<String, String> valueEscape,
                                Function<String, String> imageFallback) {
        return render(lines, context, valueEscape, imageFallback, imageFallback);
    }

    /**
     * Renders with separate image handling: {@code imageGlyphs} returns glyph characters for an
     * image (empty when the player has no pack), {@code imageFallback} is used otherwise.
     */
    public static String render(List<LineTemplate> lines, PlaceholderResolver context,
                                Function<String, String> valueEscape,
                                Function<String, String> imageFallback,
                                Function<String, String> imageGlyphs) {
        Objects.requireNonNull(lines, "lines");
        StringBuilder output = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                output.append('\n');
            }
            output.append(renderLine(lines.get(i), context, valueEscape, imageFallback, imageGlyphs));
        }
        return output.toString();
    }

    /** Renders one line to markup: mark slots, escape values, splice, done. */
    public static String renderLine(LineTemplate line, PlaceholderResolver context,
                                    Function<String, String> valueEscape,
                                    Function<String, String> imageFallback) {
        return renderLine(line, context, valueEscape, imageFallback, imageFallback);
    }

    /** Renders one line, resolving images through {@code imageGlyphs} with a text fallback. */
    public static String renderLine(LineTemplate line, PlaceholderResolver context,
                                    Function<String, String> valueEscape,
                                    Function<String, String> imageFallback,
                                    Function<String, String> imageGlyphs) {
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(valueEscape, "valueEscape");
        Objects.requireNonNull(imageFallback, "imageFallback");

        List<String> values = new ArrayList<>();
        StringBuilder markup = new StringBuilder();
        for (Part part : line.parts()) {
            if (part instanceof Part.Text text) {
                markup.append(text.text());
            } else if (part instanceof Part.Placeholder placeholder) {
                String resolved = context.resolve(placeholder.raw(), placeholder.plugin());
                // Markup placeholders (animations) carry template tags; everything else is user text.
                values.add(placeholder.markup() ? resolved : valueEscape.apply(resolved));
                markup.append(marker(values.size() - 1));
            } else if (part instanceof Part.Anim anim) {
                // Animation frames are markup; an unknown animation stays visible as its own tag so
                // a typo is reported by the server operator instead of silently disappearing.
                String frame = context.resolve("anim_" + anim.name(), "anim");
                values.add(frame.equals("%anim_" + anim.name() + "%")
                        ? Escapes.escapeMarkup("<anim:" + anim.name() + ">") : frame);
                markup.append(marker(values.size() - 1));
            } else if (part instanceof Part.Image image) {
                String glyphs = imageGlyphs.apply(image.name());
                // Glyph characters are appended raw (escaping would break them); text fallback is escaped.
                values.add(glyphs.isEmpty()
                        ? valueEscape.apply(imageFallback.apply(image.name()))
                        : glyphs);
                markup.append(marker(values.size() - 1));
            }
        }
        return splice(markup.toString(), values);
    }

    private static String marker(int slot) {
        return new StringBuilder(3).append(MARK_START).append((char) (0xE000 + slot)).append(MARK_END).toString();
    }

    private static String splice(String markup, List<String> values) {
        StringBuilder result = new StringBuilder(markup.length());
        int index = 0;
        while (index < markup.length()) {
            char current = markup.charAt(index);
            if (current == MARK_START && index + 2 < markup.length() && markup.charAt(index + 2) == MARK_END) {
                int slot = markup.charAt(index + 1) - 0xE000;
                result.append(slot >= 0 && slot < values.size() ? values.get(slot) : "");
                index += 3;
            } else {
                result.append(current);
                index++;
            }
        }
        return result.toString();
    }
}
