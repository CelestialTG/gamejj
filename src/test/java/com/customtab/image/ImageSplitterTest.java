package com.customtab.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.Test;

class ImageSplitterTest {

    private static BufferedImage image(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    }

    @Test
    void splitsIntoEqualColumns() {
        List<BufferedImage> cells = ImageSplitter.split(image(64, 16), 4, 64);

        assertEquals(4, cells.size());
        cells.forEach(cell -> {
            assertEquals(16, cell.getWidth());
            assertEquals(16, cell.getHeight());
        });
    }

    @Test
    void lastColumnKeepsRemainder() {
        List<BufferedImage> cells = ImageSplitter.split(image(50, 10), 4, 64);

        assertEquals(4, cells.size());
        assertEquals(13, cells.get(0).getWidth());
        assertEquals(11, cells.get(3).getWidth());
    }

    @Test
    void gridMatchesSplit() {
        BufferedImage source = image(100, 20);

        ImageSplitter.Grid grid = ImageSplitter.grid(source, 5);

        assertEquals(5, grid.columns());
        assertEquals(1, grid.rows());
        assertEquals(20, grid.cellWidth());
        assertEquals(20, grid.cellHeight());
    }

    @Test
    void rejectsImageTallerThanGlyphLimit() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ImageSplitter.split(image(10, 300), 1, 256));

        assertTrue(e.getMessage().contains("exceeds max glyph height"));
    }

    @Test
    void singleColumnKeepsWholeImage() {
        List<BufferedImage> cells = ImageSplitter.split(image(32, 8), 1, 64);

        assertEquals(1, cells.size());
        assertEquals(32, cells.get(0).getWidth());
    }
}
