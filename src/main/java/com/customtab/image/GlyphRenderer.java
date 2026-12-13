package com.customtab.image;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Turns {@code <image:name>} into the glyph characters the client draws.
 *
 * <p>The glyph run depends on the last built pack: until a pack exists (or when a player has not
 * accepted it), rendering falls back to text so the TAB layout stays readable.
 *
 * <p>Threading: read-only snapshot of immutable data, safe to consult from the render path.
 */
public final class GlyphRenderer {

    private final Map<String, List<Integer>> glyphs;
    private final boolean packAvailable;

    public GlyphRenderer(Map<String, List<Integer>> glyphs, boolean packAvailable) {
        this.glyphs = Map.copyOf(Objects.requireNonNull(glyphs, "glyphs"));
        this.packAvailable = packAvailable;
    }

    public static GlyphRenderer empty() {
        return new GlyphRenderer(Map.of(), false);
    }

    /** True when the image is part of the current pack. */
    public boolean has(String imageName) {
        return packAvailable && glyphs.containsKey(imageName);
    }

    /**
     * Characters for one image.
     *
     * @return glyph characters, or empty when the image is unknown or the pack is unavailable
     */
    public Optional<String> glyphsFor(String imageName) {
        if (!has(imageName)) {
            return Optional.empty();
        }
        StringBuilder out = new StringBuilder();
        for (int codePoint : glyphs.get(imageName)) {
            out.appendCodePoint(codePoint);
        }
        return Optional.of(out.toString());
    }

    /** Names of every image in the current pack, for diagnostics. */
    public List<String> images() {
        return List.copyOf(glyphs.keySet());
    }
}
