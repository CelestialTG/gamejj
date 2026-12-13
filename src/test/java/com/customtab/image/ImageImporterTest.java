package com.customtab.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ImageImporterTest {

    /** scale 2, glyph height 32: a 20 px tall source passes, a 40 px tall one must not. */
    private static final AssetBudget BUDGET = new AssetBudget(
            1024 * 1024, 512, 32, 64, 4000, 6000, 2048, 2);

    @TempDir
    Path dir;

    private Path write(String name, int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Path file = dir.resolve(name);
        ImageIO.write(image, "png", file.toFile());
        return file;
    }

    @Test
    void scalesSourceByTargetScale() throws IOException {
        BufferedImage loaded = new ImageImporter(BUDGET).load(write("logo.png", 8, 10));

        assertEquals(16, loaded.getWidth());
        assertEquals(20, loaded.getHeight());
    }

    @Test
    void rejectsHeightAfterScaling() throws IOException {
        Path file = write("tall.png", 8, 20);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new ImageImporter(BUDGET).load(file));

        assertTrue(e.getMessage().contains("after scaling"), e.getMessage());
    }

    @Test
    void rejectsUnsupportedExtension() throws IOException {
        Path file = dir.resolve("note.txt");
        Files.writeString(file, "hello");

        assertThrows(IllegalArgumentException.class, () -> new ImageImporter(BUDGET).load(file));
    }

    @Test
    void rejectsOversizedFile() throws IOException {
        Path file = write("big.png", 4, 4);
        AssetBudget tiny = new AssetBudget(10, 512, 32, 64, 4000, 6000, 2048, 1);

        assertThrows(IllegalArgumentException.class, () -> new ImageImporter(tiny).load(file));
    }
}
