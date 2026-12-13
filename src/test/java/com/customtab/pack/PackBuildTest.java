package com.customtab.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.customtab.image.AssetBudget;

class PackBuildTest {

    /** cell = 64 px wide, scale 1, so an 8 px logo is a single glyph. */
    private static final AssetBudget BUDGET = new AssetBudget(
            1024 * 1024, 512, 32, 64, 4000, 6000, 2048, 1, 16);

    @TempDir
    Path data;

    private void writeImage(String name, int width, int height) throws IOException {
        Path dir = data.resolve("images");
        Files.createDirectories(dir);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < width; x++) {
            image.setRGB(x, 0, 0xFFFF0000);
        }
        ImageIO.write(image, "png", dir.resolve(name).toFile());
    }

    @Test
    void buildsPackAndHashesIt() throws Exception {
        writeImage("logo.png", 8, 8);
        PackManager manager = new PackManager(data, BUDGET, Logger.getLogger("test"));

        PackResult result = manager.build();

        assertTrue(Files.exists(result.file()), "zip exists");
        assertEquals(40, result.sha1().length(), "sha1 hex length");
        assertTrue(result.images().containsKey("logo"));
        assertEquals(1, result.images().get("logo").size());
    }

    @Test
    void rejectsOversizedGlyphHeight() throws Exception {
        writeImage("tall.png", 8, 64);
        PackManager manager = new PackManager(data, BUDGET, Logger.getLogger("test"));

        assertThrows(RuntimeException.class, manager::build);
    }

    @Test
    void wideImageProducesSeveralGlyphs() throws Exception {
        // 500 px at 64 px cells -> 8 glyphs across 2 atlas rows (4 cells per row)
        writeImage("banner.png", 500, 16);
        PackManager manager = new PackManager(data, BUDGET, Logger.getLogger("test"));

        PackResult result = manager.build();

        assertEquals(8, result.images().get("banner").size());
    }

    @Test
    void duplicateImageNamesFail() throws Exception {
        writeImage("logo.png", 8, 8);
        Path gif = data.resolve("images").resolve("logo.gif");
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        ImageIO.write(image, "gif", gif.toFile());
        PackManager manager = new PackManager(data, BUDGET, Logger.getLogger("test"));

        RuntimeException e = assertThrows(RuntimeException.class, manager::build);
        assertTrue(e.getMessage().contains("duplicate image name"), e.getMessage());
    }

    @Test
    void failsWithNoImages() {
        PackManager manager = new PackManager(data, BUDGET, Logger.getLogger("test"));

        assertThrows(IllegalStateException.class, manager::build);
    }

    @Test
    void asyncBuildReportsFailureWithoutThrowing() throws Exception {
        PackManager manager = new PackManager(data, BUDGET, Logger.getLogger("test"));
        CompletableFuture<PackManager.Result> future = new CompletableFuture<>();

        manager.buildAsync(future::complete);

        PackManager.Result result = future.get(10, TimeUnit.SECONDS);
        assertFalse(result.ok());
        assertTrue(result.error().contains("no images"));
        manager.close(2);
    }

    @Test
    void unsafeZipEntriesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new PackFilesystem.Entry("../evil.txt", new byte[0]));
        List<PackFilesystem.Entry> entries = List.of(new PackFilesystem.Entry("pack.mcmeta", new byte[]{1}));
        assertEquals(1, entries.size());
    }
}
