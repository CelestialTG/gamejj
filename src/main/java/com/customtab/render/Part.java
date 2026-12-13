package com.customtab.render;

/**
 * One piece of a compiled template: literal text, a placeholder to resolve, or an image tag.
 *
 * <p>Parsing produces a list of parts once; rendering resolves them per player without
 * re-parsing the template string.
 */
public sealed interface Part permits Part.Text, Part.Placeholder, Part.Image {

    /** Literal text. */
    record Text(String text) implements Part {
    }

    /**
     * Placeholder reference, stored without the surrounding {@code %...%}.
     *
     * @param raw    placeholder body as written, e.g. {@code player_name} or {@code vault_balance}
     * @param plugin optional plugin prefix for PAPI identifiers ({@code vault} in
     *               {@code %vault_balance%}); {@code null} for built-ins like {@code player_name}
     */
    record Placeholder(String raw, String plugin) implements Part {
    }

    /**
     * {@code <image:name>} tag. Stage 1 renders the configured fallback text; stage 2 swaps in
     * bitmap-font glyphs generated from {@code images/<name>.png}.
     */
    record Image(String name) implements Part {
    }
}
