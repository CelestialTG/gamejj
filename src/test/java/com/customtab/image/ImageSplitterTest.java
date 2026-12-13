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
    void narrowImageIsASingleRow() {
        List<ImageSplitter.Row> sheet = ImageSplitter.sheet(image(64, 16), 256, 64);

        assertEquals(1, sheet.size());
        assertEquals(1, sheet.get(0).cells().size());
        assertEquals(64, sheet.get(0).cells().get(0).getWidth());
        assertEquals(16, sheet.get(0).cells().get(0).getHeight());
    }

    @Test
    void wideImageWrapsIntoRows() {
        // 600 px wide, cells are at most 256 px -> 3 cells, 2 rows (256 + 256, 88)
        List<ImageSplitter.Row> sheet = ImageSplitter.sheet(image(600, 16), 256, 64);

        assertEquals(2, sheet.size());
        assertEquals(2, sheet.get(0).cells().size());
        assertEquals(1, sheet.get(1).cells().size());
        assertEquals(88, sheet.get(1).cells().get(0).getWidth());
    }

    @Test
    void widthNeverExceedsAtlasAcrossRows() {
        List<ImageSplitter.Row> sheet = ImageSplitter.sheet(image(600, 8), 256, 64);

        sheet.forEach(row -> assertTrue(row.width() <= 256, "row width " + row.width()));
    }

    @Test
    void cellCountMatchesCells() {
        BufferedImage source = image(600, 8);

        assertEquals(3, ImageSplitter.cellCount(source, 256));
        assertEquals(3, ImageSplitter.sheet(source, 256, 64).stream()
                .mapToInt(row -> row.cells().size()).sum());
    }

    @Test
    void rejectsImageTallerThanGlyphLimit() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ImageSplitter.sheet(image(10, 300), 256, 256));

        assertTrue(e.getMessage().contains("exceeds the glyph height limit"));
    }
}
