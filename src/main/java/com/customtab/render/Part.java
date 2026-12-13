package com.customtab.render;

/**
 * One piece of a compiled template: literal text, a placeholder to resolve, or an image tag.
 *
 * <p>Parsing produces a list of parts once; rendering resolves them per player without
 * re-parsing the template string.
 */
public sealed interface Part permits Part.Text, Part.Placeholder, Part.Image, Part.Anim {

    /** Literal text. */
    record Text(String text) implements Part {
    }

    /**
     * Placeholder reference, stored without the surrounding {@code %...%}.
     *
     * @param raw    placeholder body as written, e.g. {@code player_name} or {@code vault_balance}
     * @param plugin optional plugin prefix for PAPI identifiers ({@code vault} in
     *               {@code %vault_balance%}); {@code null} for built-ins like {@code player_name}
     * @param markup when true the resolved value is template markup (for example the frame of an
     *               animation) and is spliced into the line without escaping. Only resolvers that
     *               build markup from admin-written configuration may set this; player-provided
     *               values must always stay escaped.
     */
    record Placeholder(String raw, String plugin, boolean markup) implements Part {

        /** Value placeholder: the resolved text is escaped before it reaches the parser. */
        public Placeholder(String raw, String plugin) {
            this(raw, plugin, false);
        }
    }

    /**
     * {@code <image:name>} tag. Stage 1 renders the configured fallback text; stage 2 swaps in
     * bitmap-font glyphs generated from {@code images/<name>.png}.
     */
    record Image(String name) implements Part {
    }

    /**
     * {@code <anim:name>} tag: the frame of an animation, spliced as markup.
     *
     * <p>Equivalent to {@code %anim:name%}; the tag form exists because it reads better inside a
     * line of markup and cannot be confused with a plain-text placeholder.
     */
    record Anim(String name) implements Part {
    }
}
