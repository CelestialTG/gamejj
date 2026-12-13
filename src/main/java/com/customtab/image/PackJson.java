package com.customtab.image;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builds the JSON files of a resource pack: {@code pack.mcmeta} and bitmap font providers.
 *
 * <p>A bitmap provider describes a grid: {@code chars} is a list of rows, each row is a list of
 * code points, and row {@code i} of the list corresponds to row {@code i} of the atlas image. The
 * cell size is derived from {@code height} and the image metrics. This is why an image wider than
 * the atlas is split into several rows rather than into several providers: one provider per image
 * keeps the glyph order predictable and the JSON small.
 *
 * <p>Pure string building: no IO, easy to test and diff.
 */
public final class PackJson {

    /** Atlas sheet size; vanilla requires 256x256 for every bitmap page. */
    public static final int ATLAS_SIZE = 256;

    private PackJson() {
    }

    /** {@code pack.mcmeta} for a pack format range. */
    public static String packMeta(int description) {
        return "{\n"
                + "  \"pack\": {\n"
                + "    \"pack_format\": 34,\n"
                + "    \"supported_formats\": [34, 99],\n"
                + "    \"description\": \"CustomTAB generated assets #" + description + "\"\n"
                + "  }\n"
                + "}\n";
    }

    /**
     * Provider object for one image atlas, ready to be placed into a font JSON.
     *
     * @param atlasPath path inside the pack, e.g. {@code customtab:font/logo_0.png}
     * @param ascent    vertical ascent of the glyph cells
     * @param height    glyph cell height
     * @param rows      code points laid out row by row; row count must match the atlas rows
     */
    public static Map<String, Object> provider(String atlasPath, int ascent, int height,
                                               List<List<Integer>> rows) {
        Objects.requireNonNull(atlasPath, "atlasPath");
        Objects.requireNonNull(rows, "rows");
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("provider needs at least one row");
        }
        List<List<String>> chars = rows.stream()
                .map(row -> row.stream().map(PackJson::character).toList())
                .toList();
        // LinkedHashMap: Map.of has no defined order and the JSON must be byte-stable.
        Map<String, Object> provider = new java.util.LinkedHashMap<>();
        provider.put("type", "bitmap");
        provider.put("file", atlasPath);
        provider.put("ascent", ascent);
        provider.put("height", height);
        provider.put("chars", chars);
        return provider;
    }

    /**
     * One bitmap provider for one atlas page (legacy single-row shape).
     *
     * @deprecated prefer {@link #provider(String, int, int, List)} and {@link #font(List)}.
     */
    @Deprecated(forRemoval = false)
    public static String bitmapProvider(String atlasPath, int ascent, int height,
                                        List<List<Integer>> rows) {
        return font(List.of(provider(atlasPath, ascent, height, rows)));
    }

    /** Font JSON from ready provider objects, e.g. `assets/customtab/font/default.json`. */
    public static String font(List<Map<String, Object>> providers) {
        Objects.requireNonNull(providers, "providers");
        StringBuilder json = new StringBuilder("{\n  \"providers\": [\n");
        for (int i = 0; i < providers.size(); i++) {
            json.append("    ").append(toJson(providers.get(i)));
            if (i < providers.size() - 1) {
                json.append(',');
            }
            json.append('\n');
        }
        json.append("  ]\n}\n");
        return json.toString();
    }

    /**
     * Renders a value tree as JSON with deterministic key order and escaped strings.
     * Supports maps, lists, strings, numbers and booleans - enough for pack metadata.
     */
    public static String toJson(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String text) {
            return '"' + escape(text) + '"';
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Map<?, ?> map) {
            StringBuilder out = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) {
                    out.append(", ");
                }
                first = false;
                out.append('"').append(entry.getKey()).append("\": ").append(toJson(entry.getValue()));
            }
            return out.append('}').toString();
        }
        if (value instanceof List<?> list) {
            StringBuilder out = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    out.append(", ");
                }
                out.append(toJson(list.get(i)));
            }
            return out.append(']').toString();
        }
        throw new IllegalArgumentException("unsupported JSON value: " + value.getClass());
    }

    private static String character(int codePoint) {
        return new String(Character.toChars(codePoint));
    }

    private static String escape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20 || c > 0x7F) {
                        // Non-ASCII (PUA glyph characters) escaped: valid JSON and byte-stable.
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }
}
