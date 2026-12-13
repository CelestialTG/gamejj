package com.customtab.image;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Splits a scaled image into a grid of glyph cells.
 *
 * <p>A bitmap font glyph is a rectangle, and a TAB line is a sequence of glyphs, so one image is
 * laid out as rows of cells: {@code columns x rows}. The split is deterministic for a given image
 * and budget, which keeps generated glyph codes stable across rebuilds.
 *
 * <p>Pure logic (no IO, no Bukkit): feeding it a {@link BufferedImage} is fully unit-testable.
 */
public final class ImageSplitter {

    private ImageSplitter() {
    }

    /**
     * Splits the image into cells of roughly {@code cellWidth x cellHeight}.
     *
     * @param columns number of cells per row (1 or more)
     * @return cells in reading order (left to right, top to bottom)
     * @throws IllegalArgumentException when the resulting cell would exceed the glyph height limit
     */
    public static List<BufferedImage> split(BufferedImage source, int columns, int maxGlyphHeight) {
        Objects.requireNonNull(source, "source");
        if (columns < 1) {
            throw new IllegalArgumentException("columns must be >= 1");
        }
        int height = source.getHeight();
        if (height > maxGlyphHeight) {
            throw new IllegalArgumentException("image height " + height
                    + " exceeds max glyph height " + maxGlyphHeight
                    + "; use more rows or a smaller image");
        }
        int cellWidth = (source.getWidth() + columns - 1) / columns;
        List<BufferedImage> cells = new ArrayList<>(columns);
        for (int column = 0; column < columns; column++) {
            int x = column * cellWidth;
            int width = Math.min(cellWidth, source.getWidth() - x);
            if (width <= 0) {
                break;
            }
            cells.add(source.getSubimage(x, 0, width, height));
        }
        return List.copyOf(cells);
    }

    /** Cell grid dimensions for a given column count. */
    public static Grid grid(BufferedImage source, int columns) {
        int cellWidth = (source.getWidth() + columns - 1) / columns;
        int usedColumns = (source.getWidth() + cellWidth - 1) / cellWidth;
        return new Grid(usedColumns, 1, cellWidth, source.getHeight());
    }

    /**
     * @param columns cell count in use
     * @param rows    always 1: vertical stacking is done with multiple template lines
     * @param cellWidth  width of one cell
     * @param cellHeight height of one cell
     */
    public record Grid(int columns, int rows, int cellWidth, int cellHeight) {

        public int cellCount() {
            return columns * rows;
        }
    }
}
