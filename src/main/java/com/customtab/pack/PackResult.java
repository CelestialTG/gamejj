package com.customtab.pack;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Outcome of one pack build: where the ZIP is, its hash, and how glyphs map to images.
 *
 * @param file       published ZIP path (inside {@code resourcepack/versions/})
 * @param sha1       SHA-1 of the published file
 * @param version    monotonically growing build number
 * @param images     per-image glyph codes, image name -> code points in cell order
 * @param cellHeight glyph cell height used for rendering
 * @param warnings   non-fatal notes for the admin (empty when clean)
 */
public record PackResult(Path file, String sha1, long version,
                         Map<String, List<Integer>> images, int cellHeight,
                         List<String> warnings) {

    public PackResult {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sha1, "sha1");
        images = Map.copyOf(images);
        warnings = List.copyOf(warnings);
    }

    public boolean ok() {
        return true;
    }
}
