package com.customtab.image;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Splits a scaled image into glyph cells laid out as a sprite sheet.
 *
 * <p>A bitmap font draws a grid: the atlas is a rectangle cut into equal cells, and the
 * {@code chars} rows of the provider follow the atlas rows. An image is therefore cut into
 * fixed-width cells, laid out left to right, wrapping to a new row when the atlas width is reached.
 *
 * <p>Pure logic (no IO, no Bukkit): fully unit-testable.
 */
public final class ImageSplitter {

    private ImageSplitter() {
    }

    /** Row of cells produced by a split. */
    public record Row(List<BufferedImage> cells, int width) {

        public Row {
            cells = List.copyOf(cells);
        }
    }

    /**
     * Cuts the image into cells of equal width, wrapped into rows that fit {@code maxWidth}.
     *
     * @param source         scaled image
     * @param maxWidth       atlas width available for one row (256)
     * @param maxGlyphHeight tallest allowed cell height
     * @throws IllegalArgumentException when the image is taller than the limit
     */
    public static List<Row> sheet(BufferedImage source, int maxWidth, int maxGlyphHeight) {
        Objects.requireNonNull(source, "source");
        if (maxWidth < 1) {
            throw new IllegalArgumentException("maxWidth must be >= 1");
        }
        if (source.getHeight() > maxGlyphHeight) {
            throw new IllegalArgumentException("image height " + source.getHeight()
                    + " exceeds the glyph height limit " + maxGlyphHeight
                    + "; lower resource-pack.assets.target-scale or the source height");
        }
        int cellWidth = Math.min(source.getWidth(), maxWidth);
        int cells = (source.getWidth() + cellWidth - 1) / cellWidth;
        int perRow = Math.max(1, maxWidth / cellWidth);

        List<Row> rows = new ArrayList<>();
        for (int start = 0; start < cells; start += perRow) {
            int end = Math.min(start + perRow, cells);
            List<BufferedImage> rowCells = new ArrayList<>(end - start);
            for (int index = start; index < end; index++) {
                int x = index * cellWidth;
                int width = Math.min(cellWidth, source.getWidth() - x);
                rowCells.add(source.getSubimage(x, 0, width, source.getHeight()));
            }
            rows.add(new Row(rowCells, rowCells.size() * cellWidth));
        }
        return List.copyOf(rows);
    }

    /** Total cells for an image when cell width is capped at the atlas width. */
    public static int cellCount(BufferedImage source, int maxWidth) {
        int cellWidth = Math.min(source.getWidth(), maxWidth);
        return Math.max(1, (source.getWidth() + cellWidth - 1) / cellWidth);
    }
}
