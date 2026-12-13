package com.customtab.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.Test;

class ImageSplitterTest {

    private static final int ATLAS = 256;
    private static final int CELL = 64;

    private static BufferedImage image(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    }

    @Test
    void narrowImageIsOneCell() {
        List<ImageSplitter.Row> sheet = ImageSplitter.sheet(image(64, 16), ATLAS, 64, CELL);

        assertEquals(1, sheet.size());
        assertEquals(1, sheet.get(0).cells().size());
        assertEquals(64, sheet.get(0).cells().get(0).getWidth());
        assertEquals(16, sheet.get(0).cells().get(0).getHeight());
    }

    @Test
    void cellWidthIsFixedAcrossCells() {
        List<ImageSplitter.Row> sheet = ImageSplitter.sheet(image(200, 16), ATLAS, 64, CELL);

        // 200 / 64 -> 4 cells: 64, 64, 64, 8
        assertEquals(1, sheet.size());
        assertEquals(4, sheet.get(0).cells().size());
        assertEquals(64, sheet.get(0).cells().get(1).getWidth());
        assertEquals(8, sheet.get(0).cells().get(3).getWidth());
    }

    @Test
    void wideImageWrapsAfterFourCells() {
        // 4 cells of 64 px fill one atlas row; 600 px needs 10 cells -> 3 rows
        List<ImageSplitter.Row> sheet = ImageSplitter.sheet(image(600, 16), ATLAS, 64, CELL);

        assertEquals(3, sheet.size());
        assertEquals(4, sheet.get(0).cells().size());
        assertEquals(4, sheet.get(1).cells().size());
        assertEquals(2, sheet.get(2).cells().size());
    }

    @Test
    void rowWidthNeverExceedsAtlas() {
        List<ImageSplitter.Row> sheet = ImageSplitter.sheet(image(600, 8), ATLAS, 64, CELL);

        sheet.forEach(row -> assertTrue(row.width() <= ATLAS, "row width " + row.width()));
    }

    @Test
    void cellCountMatchesSheetCells() {
        BufferedImage source = image(600, 8);

        assertEquals(10, ImageSplitter.cellCount(source, CELL));
        assertEquals(10, ImageSplitter.sheet(source, ATLAS, 64, CELL).stream()
                .mapToInt(row -> row.cells().size()).sum());
    }

    @Test
    void rejectsImageTallerThanGlyphLimit() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ImageSplitter.sheet(image(10, 300), ATLAS, 256, CELL));

        assertTrue(e.getMessage().contains("exceeds the glyph height limit"));
    }

    @Test
    void rejectsCellWiderThanAtlas() {
        assertThrows(IllegalArgumentException.class,
                () -> ImageSplitter.sheet(image(10, 10), ATLAS, 64, 300));
    }
}
