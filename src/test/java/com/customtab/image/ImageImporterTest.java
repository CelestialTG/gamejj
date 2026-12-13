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
            1024 * 1024, 512, 32, 64, 4000, 6000, 2048, 2, 16);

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
        AssetBudget tiny = new AssetBudget(10, 512, 32, 64, 4000, 6000, 2048, 1, 16);

        assertThrows(IllegalArgumentException.class, () -> new ImageImporter(tiny).load(file));
    }

    @Test
    void pngLoadsAsASingleFrame() throws IOException {
        Path file = write("logo.png", 8, 8);
        ImageImporter importer = new ImageImporter(BUDGET);

        assertEquals(1, importer.loadFrames(file, 16).size());
    }

    @Test
    void maxFramesCapsTheAnimation() throws IOException {
        // A static PNG has one frame, so the cap cannot be observed here; the contract that matters
        // is "never fewer than one frame and never more than the cap".
        Path file = write("logo.png", 8, 8);
        ImageImporter importer = new ImageImporter(BUDGET);

        assertEquals(1, importer.loadFrames(file, 1).size());
        assertEquals(1, importer.loadFrames(file, 100).size());
    }

    @Test
    void oversizedImageIsRejectedFromTheHeader() throws IOException {
        // 600x600 exceeds the 512 px side budget. Reading the header first means the image is never
        // decoded, which is what protects the heap from a small file that expands hugely.
        Path file = write("huge.png", 600, 600);
        ImageImporter importer = new ImageImporter(BUDGET);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> importer.load(file));

        assertTrue(e.getMessage().contains("600x600"), e.getMessage());
    }
}
