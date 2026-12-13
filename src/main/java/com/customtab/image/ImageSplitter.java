package com.customtab.image;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Splits a scaled image into a sprite sheet of glyph cells.
 *
 * <p>A bitmap font draws a grid: the atlas is cut into equal cells, and the {@code chars} rows of the
 * provider follow the atlas rows. The cell size is a design parameter, because it decides how large
 * the image appears in-game: a glyph is drawn at the cell size. So the cell width comes from the
 * budget, and the image is cut into {@code ceil(width / cellWidth)} cells, wrapped into rows of
 * {@code floor(atlasWidth / cellWidth)} cells.
 *
 * <p>Pure logic (no IO, no Bukkit): fully unit-testable.
 */
public final class ImageSplitter {

    private ImageSplitter() {
    }

    /** One row of cells and its total width in pixels. */
    public record Row(List<BufferedImage> cells, int width) {

        public Row {
            cells = List.copyOf(cells);
        }
    }

    /**
     * Cuts the image into cells of {@code cellWidth} px, wrapped into rows that fit {@code maxWidth}.
     *
     * @param source         scaled image
     * @param maxWidth       atlas width available for one row (256)
     * @param maxGlyphHeight tallest allowed cell height
     * @param cellWidth      desired cell width in pixels, {@code 1..maxWidth}
     * @throws IllegalArgumentException when the image is taller than the limit or the cell is too wide
     */
    public static List<Row> sheet(BufferedImage source, int maxWidth, int maxGlyphHeight, int cellWidth) {
        Objects.requireNonNull(source, "source");
        if (maxWidth < 1) {
            throw new IllegalArgumentException("maxWidth must be >= 1");
        }
        if (cellWidth < 1 || cellWidth > maxWidth) {
            throw new IllegalArgumentException("cell width " + cellWidth + " must be 1.." + maxWidth);
        }
        if (source.getHeight() > maxGlyphHeight) {
            throw new IllegalArgumentException("image height " + source.getHeight()
                    + " exceeds the glyph height limit " + maxGlyphHeight
                    + "; lower resource-pack.assets.target-scale or the source height");
        }
        int width = source.getWidth();
        int perRow = Math.max(1, maxWidth / cellWidth);
        int cells = (width + cellWidth - 1) / cellWidth;

        List<Row> rows = new ArrayList<>();
        int index = 0;
        while (index < cells) {
            List<BufferedImage> rowCells = new ArrayList<>(perRow);
            for (int slot = 0; slot < perRow && index < cells; slot++, index++) {
                int x = index * cellWidth;
                int cellPixels = Math.min(cellWidth, width - x);
                if (cellPixels <= 0) {
                    break;
                }
                rowCells.add(source.getSubimage(x, 0, cellPixels, source.getHeight()));
            }
            if (rowCells.isEmpty()) {
                break;
            }
            rows.add(new Row(rowCells, rowCells.size() * cellWidth));
        }
        return List.copyOf(rows);
    }

    /** Total cells for an image at the given cell width. */
    public static int cellCount(BufferedImage source, int cellWidth) {
        return Math.max(1, (source.getWidth() + cellWidth - 1) / cellWidth);
    }

    /** How many cells fit one atlas row. */
    public static int cellsPerRow(int maxWidth, int cellWidth) {
        return Math.max(1, maxWidth / Math.max(1, cellWidth));
    }
}
