package com.customtab.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A compiled template line: an immutable list of {@link Part}s.
 *
 * <p>Supported syntax:
 * <ul>
 *   <li>MiniMessage tags ({@code <gradient:#55AAFF:#AA55FF>}, {@code <gray>}) are passed through
 *       to the text renderer untouched;</li>
 *   <li>{@code %placeholder%} - a placeholder, resolved through {@link PlaceholderResolver};</li>
 *   <li>{@code <image:name>} - an image tag, rendered as a glyph component (stage 2) or the
 *       configured fallback text (stage 1).</li>
 * </ul>
 *
 * <p>Parsing happens once per line; rendering resolves the parts per player without re-parsing
 * and without touching the user's template string again.
 */
public final class LineTemplate {

    private static final Pattern TOKEN =
            Pattern.compile("%([^%]*)%|<image:([A-Za-z0-9_]+)>|<anim:([A-Za-z0-9_-]+)>");
    /**
     * Identifier body: letters, digits, underscores and dashes, plus a single {@code :} separator
     * for the documented {@code %anim:id%} form.
     *
     * <p>A dash is allowed because ids are config section names and {@code server-name} is the
     * shipped example; it is only valid between two alphanumerics, so an id can never end with one.
     * The rule is the same on both sides of the separator, otherwise {@code %anim:id%} and
     * {@code %anim_id%} would accept different ids.
     */
    private static final Pattern VALID_PLACEHOLDER = Pattern.compile(
            "[A-Za-z0-9_]+(?:-[A-Za-z0-9_]+)*(?::[A-Za-z0-9_]+(?:-[A-Za-z0-9_]+)*)?");
    /** Integration prefixes that turn {@code %plugin_name%} into an external placeholder. */
    private static final java.util.Set<String> KNOWN_PLUGIN_PREFIXES =
            java.util.Set.of("papi", "vault", "luckperms", "miniplaceholders", "anim");

    private final String source;
    private final List<Part> parts;

    private LineTemplate(String source, List<Part> parts) {
        this.source = source;
        this.parts = List.copyOf(parts);
    }

    /**
     * Compiles a template line.
     *
     * @throws IllegalArgumentException when a placeholders or image body is not a valid
     *                                  identifier, with the offending text included
     */
    public static LineTemplate compile(String source) {
        Objects.requireNonNull(source, "source");
        List<Part> parts = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(source);
        int last = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                parts.add(new Part.Text(source.substring(last, matcher.start())));
            }
            if (matcher.group(1) != null) {
                String raw = matcher.group(1);
                if (!VALID_PLACEHOLDER.matcher(raw).matches()) {
                    throw new IllegalArgumentException("Invalid placeholder '%" + raw + "%' in '"
                            + source + "': use letters, digits, underscores or dashes");
                }
                // %anim:id% and %anim_id% are the same placeholder. The canonical internal name keeps
                // the dash (the id is used as the config key), so only the separator is normalised.
                int colon = raw.indexOf(':');
                if (colon > 0) {
                    raw = raw.substring(0, colon) + "_" + raw.substring(colon + 1);
                }
                int underscore = raw.indexOf('_');
                String plugin = null;
                if (underscore > 0) {
                    // Only treat a known integration prefix as external; otherwise the whole
                    // identifier is a built-in name such as server_online or player_world.
                    String candidate = raw.substring(0, underscore);
                    if (KNOWN_PLUGIN_PREFIXES.contains(candidate)) {
                        plugin = candidate;
                    }
                }
                // Animation frames are markup built from admin configuration: splice them raw.
                parts.add(new Part.Placeholder(raw, plugin, "anim".equals(plugin)));
            } else if (matcher.group(2) != null) {
                parts.add(new Part.Image(matcher.group(2)));
            } else {
                parts.add(new Part.Anim(matcher.group(3)));
            }
            last = matcher.end();
        }
        if (last < source.length()) {
            parts.add(new Part.Text(source.substring(last)));
        }
        if (parts.isEmpty()) {
            parts.add(new Part.Text(""));
        }
        return new LineTemplate(source, parts);
    }

    /** Original template string, useful for diagnostics. */
    public String source() {
        return source;
    }

    /** Immutable parts of this line. */
    public List<Part> parts() {
        return parts;
    }

    /** True when the line has no visible content (blank lines are valid dividers). */
    public boolean isBlank() {
        return parts.stream().allMatch(part -> part instanceof Part.Text text && text.text().isBlank());
    }

    /**
     * The line with placeholders and images replaced by a neutral letter, used to validate the
     * MiniMessage part alone at load time (strict mode catches typos before they reach players).
     */
    public String validationMarkup() {
        StringBuilder markup = new StringBuilder();
        for (Part part : parts) {
            if (part instanceof Part.Text text) {
                markup.append(text.text());
            } else {
                markup.append('x');
            }
        }
        return markup.toString();
    }

    /** Placeholders used by this line, without duplicates and without the {@code %...%} wrapper. */
    public List<String> placeholders() {
        return parts.stream()
                .filter(Part.Placeholder.class::isInstance)
                .map(Part.Placeholder.class::cast)
                .map(Part.Placeholder::raw)
                .distinct()
                .toList();
    }

    /** Animation names used by {@code <anim:name>} tags on this line. */
    public List<String> animations() {
        return parts.stream()
                .filter(Part.Anim.class::isInstance)
                .map(Part.Anim.class::cast)
                .map(Part.Anim::name)
                .toList();
    }

    /** Image names used by this line. */
    public List<String> images() {
        return parts.stream()
                .filter(Part.Image.class::isInstance)
                .map(Part.Image.class::cast)
                .map(Part.Image::name)
                .toList();
    }

    @Override
    public String toString() {
        return "LineTemplate[" + source + "]";
    }
}
