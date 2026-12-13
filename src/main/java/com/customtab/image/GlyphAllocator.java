package com.customtab.image;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Assigns reserved Private Use Area code points to glyphs.
 *
 * <p>Allocation strategy:
 * <ul>
 *   <li>the PUA range {@code E000..F8FF} is used, minus the ranges already taken by icons/fonts
 *       of other plugins that this project may extend later (kept out via {@code firstCodePoint});</li>
 *   <li>each image gets a contiguous block of {@code cellCount} code points, so a glyph code is a
 *       simple arithmetic function of the image name, its index in the registry and the cell index;</li>
 *   <li>allocation is deterministic: the same registry state always yields the same codes, which is
 *       what makes pack versions and font JSON reproducible.</li>
 * </ul>
 *
 * <p>Pure logic, unit-tested without a server.
 */
public final class GlyphAllocator {

    public static final int FIRST_CODE_POINT = 0xE000;
    public static final int LAST_CODE_POINT = 0xF8FF;

    private GlyphAllocator() {
    }

    /**
     * @param images ordered registry entries (image name -> cell count)
     * @param firstCodePoint first usable code point (>= {@link #FIRST_CODE_POINT})
     * @param maxCodes       hard cap on total codes
     * @return allocation map, image name -> list of code points in cell order
     * @throws IllegalArgumentException when the allocation would exceed the cap
     */
    public static Map<String, List<Integer>> allocate(Map<String, Integer> images,
                                                      int firstCodePoint, int maxCodes) {
        Objects.requireNonNull(images, "images");
        if (firstCodePoint < FIRST_CODE_POINT || firstCodePoint > LAST_CODE_POINT) {
            throw new IllegalArgumentException("firstCodePoint must be inside the PUA range");
        }
        Map<String, List<Integer>> result = new LinkedHashMap<>();
        int next = firstCodePoint;
        int used = 0;
        for (Map.Entry<String, Integer> entry : images.entrySet()) {
            int cells = Objects.requireNonNull(entry.getValue(), "cell count");
            if (cells < 1) {
                throw new IllegalArgumentException("image '" + entry.getKey() + "' has no cells");
            }
            if (used + cells > maxCodes) {
                throw new IllegalArgumentException("glyph budget exceeded: " + (used + cells)
                        + " > " + maxCodes + " (failed at image '" + entry.getKey() + "')");
            }
            List<Integer> codes = new ArrayList<>(cells);
            for (int i = 0; i < cells; i++) {
                int code = next++;
                if (code > LAST_CODE_POINT) {
                    throw new IllegalArgumentException("PUA space exhausted at image '"
                            + entry.getKey() + "'");
                }
                codes.add(code);
            }
            result.put(entry.getKey(), List.copyOf(codes));
            used += cells;
        }
        return result;
    }

    /** Character for a code point, for building font JSON and template components. */
    public static String character(int codePoint) {
        return new String(Character.toChars(codePoint));
    }

    /** Number of codes still free, kept for diagnostics. */
    public static int remaining(int firstCodePoint, int maxCodes) {
        return maxCodes - (firstCodePoint - FIRST_CODE_POINT);
    }
}
