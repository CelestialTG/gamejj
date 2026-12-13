package com.customtab.image;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Builds the JSON files of a resource pack: {@code pack.mcmeta} and the bitmap font provider.
 *
 * <p>The bitmap font provider layout (verified against vanilla and common plugin packs):
 * <pre>
 * {
 *   "providers": [{
 *     "type": "bitmap",
 *     "file": "customtab:font/atlas.png",
 *     "ascent": 0,
 *     "height": 16,
 *     "chars": ["\uE000"]
 *   }]
 * }
 * </pre>
 * Rows of {@code chars} correspond to rows of the atlas image; code points in a row are separated by
 * the separator shown in the next row of the same size. This class emits a single row per atlas row.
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
     * One bitmap provider for one atlas page.
     *
     * @param atlasPath path inside the pack, e.g. {@code customtab:font/logo_0.png}
     * @param ascent    vertical ascent of the glyph cells
     * @param height    glyph cell height
     * @param rows      code points laid out row by row
     */
    public static String bitmapProvider(String atlasPath, int ascent, int height,
                                        List<List<Integer>> rows) {
        Objects.requireNonNull(atlasPath, "atlasPath");
        Objects.requireNonNull(rows, "rows");
        StringBuilder json = new StringBuilder();
        json.append("{\n  \"providers\": [\n");
        for (int i = 0; i < rows.size(); i++) {
            json.append("    {\n");
            json.append("      \"type\": \"bitmap\",\n");
            json.append("      \"file\": \"").append(atlasPath).append("\",\n");
            json.append("      \"ascent\": ").append(ascent).append(",\n");
            json.append("      \"height\": ").append(height).append(",\n");
            json.append("      \"chars\": [");
            List<Integer> row = rows.get(i);
            for (int c = 0; c < row.size(); c++) {
                if (c > 0) {
                    json.append(", ");
                }
                json.append('"').append(escape(character(row.get(c)))).append('"');
            }
            json.append("]\n    }");
            if (i < rows.size() - 1) {
                json.append(',');
            }
            json.append('\n');
        }
        json.append("  ]\n}\n");
        return json.toString();
    }

    /** Font JSON from ready provider objects (used when several images share one font file). */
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
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else if (c > 0x7F) {
                        // Non-ASCII (PUA glyph characters) as \\uXXXX: valid JSON, byte-stable.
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
