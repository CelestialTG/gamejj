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
 * @param frames     per-image glyph runs, image name -> one run per frame (a still image has one)
 * @param cellHeight glyph cell height used for rendering
 * @param warnings   non-fatal notes for the admin (empty when clean)
 */
public record PackResult(Path file, String sha1, long version,
                         Map<String, List<Integer>> images, int cellHeight,
                         List<String> warnings, Map<String, List<List<Integer>>> frames) {

    public PackResult {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sha1, "sha1");
        images = Map.copyOf(images);
        warnings = List.copyOf(warnings);
        Map<String, List<List<Integer>>> safeFrames = new java.util.LinkedHashMap<>();
        frames.forEach((name, runs) -> safeFrames.put(name,
                runs.stream().map(List::copyOf).toList()));
        frames = Map.copyOf(safeFrames);
    }

    /** Convenience for still images: one frame per image. */
    public PackResult(Path file, String sha1, long version, Map<String, List<Integer>> images,
                      int cellHeight, List<String> warnings) {
        this(file, sha1, version, images, cellHeight, warnings, singleFrame(images));
    }

    private static Map<String, List<List<Integer>>> singleFrame(Map<String, List<Integer>> images) {
        Map<String, List<List<Integer>>> out = new java.util.LinkedHashMap<>();
        images.forEach((name, codes) -> out.put(name, List.of(List.copyOf(codes))));
        return out;
    }

    public boolean ok() {
        return true;
    }
}
