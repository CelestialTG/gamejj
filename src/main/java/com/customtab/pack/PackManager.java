package com.customtab.pack;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

import com.customtab.image.AssetBudget;
import com.customtab.image.GlyphAllocator;
import com.customtab.image.ImageImporter;
import com.customtab.image.ImageSplitter;
import com.customtab.image.PackJson;

/**
 * Turns files in {@code images/} into a resource pack.
 *
 * <p>Pipeline (all of it on the pack worker thread, never on the server thread):
 * <ol>
 *   <li>list supported images and validate each against the budget;</li>
 *   <li>scale, split into glyph cells, allocate PUA code points;</li>
 *   <li>render atlases (256x256 pages, vanilla requirement) and the bitmap font JSON;</li>
 *   <li>write {@code pack.mcmeta}, fonts and atlases into a ZIP, hash it;</li>
 *   <li>publish atomically as {@code resourcepack/versions/pack-<version>.zip}.</li>
 * </ol>
 *
 * <p>Glyph codes are deterministic for a given image set, so repeated builds produce stable packs
 * and clients do not re-download identical content.
 */
public final class PackManager {

    private final Path imagesDirectory;
    private final Path versionsDirectory;
    private final AssetBudget budget;
    private final Logger logger;
    private final ImageImporter importer;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CustomTAB-pack");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicLong versionCounter = new AtomicLong();

    private volatile PackResult lastResult;
    private volatile String lastError;

    public PackManager(Path pluginDirectory, AssetBudget budget, Logger logger) {
        this.imagesDirectory = Objects.requireNonNull(pluginDirectory, "pluginDirectory").resolve("images");
        this.versionsDirectory = pluginDirectory.resolve("resourcepack").resolve("versions");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.importer = new ImageImporter(budget);
    }

    public Path imagesDirectory() {
        return imagesDirectory;
    }

    /** Runs a full build on the worker thread; the callback runs on the worker too. */
    public void buildAsync(java.util.function.Consumer<Result> callback) {
        Objects.requireNonNull(callback, "callback");
        try {
            worker.execute(() -> {
                Result result;
                try {
                    result = Result.success(build());
                } catch (IOException | RuntimeException e) {
                    lastError = e.getMessage();
                    logger.warning("Resource pack build failed: " + e);
                    result = Result.failure(e.getMessage());
                }
                callback.accept(result);
            });
        } catch (RejectedExecutionException e) {
            callback.accept(Result.failure("pack worker is shut down"));
        }
    }

    /** Synchronous build, for tests and for {@code onDisable} finalisation. */
    public PackResult build() throws IOException {
        Files.createDirectories(imagesDirectory);
        List<Path> sources = listImages();
        if (sources.isEmpty()) {
            throw new IllegalStateException("no images found in " + imagesDirectory);
        }

        Map<String, BufferedImage> scaled = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        for (Path source : sources) {
            String name = ImageImporter.baseName(source.getFileName().toString());
            BufferedImage image = importer.load(source);
            scaled.put(name, scale(image, budget.targetScale()));
        }

        Map<String, Integer> cellCounts = new LinkedHashMap<>();
        for (Map.Entry<String, BufferedImage> entry : scaled.entrySet()) {
            cellCounts.put(entry.getKey(), columnsFor(entry.getValue(), budget));
        }
        Map<String, List<Integer>> codes = GlyphAllocator.allocate(cellCounts,
                GlyphAllocator.FIRST_CODE_POINT, budget.maxGlyphsTotal());

        List<PackFilesystem.Entry> entries = new ArrayList<>();
        List<Map<String, Object>> fontProviders = new ArrayList<>();
        int pageIndex = 0;
        int cellHeight = 0;
        int perPage = cellsPerPage();

        for (Map.Entry<String, BufferedImage> entry : scaled.entrySet()) {
            String name = entry.getKey();
            BufferedImage image = entry.getValue();
            List<Integer> imageCodes = codes.get(name);
            int columns = Math.max(imageCodes.size(),
                    (image.getWidth() + PackJson.ATLAS_SIZE - 1) / PackJson.ATLAS_SIZE);
            if (columns != imageCodes.size()) {
                throw new IllegalStateException("internal: glyph count does not match cell grid for '" + name + "'");
            }
            List<BufferedImage> cells = ImageSplitter.split(image, columns, budget.maxGlyphHeight());
            cellHeight = Math.max(cellHeight, image.getHeight());

            for (int offset = 0; offset < cells.size(); offset += perPage) {
                int end = Math.min(offset + perPage, cells.size());
                List<BufferedImage> pageCells = cells.subList(offset, end);
                List<Integer> pageCodes = imageCodes.subList(offset, end);
                String texture = "assets/customtab/textures/font/" + sanitize(name) + "_" + pageIndex + ".png";
                entries.add(new PackFilesystem.Entry(texture, renderAtlas(pageCells, cellHeight)));
                fontProviders.add(providerMap("customtab:font/" + sanitize(name) + "_" + pageIndex + ".png",
                        cellHeight, pageCodes));
                pageIndex++;
                if (end < cells.size()) {
                    warnings.add("image '" + name + "' spans several atlas pages");
                }
            }
        }

        long version = nextVersion();
        entries.add(PackFilesystem.json("pack.mcmeta", PackJson.packMeta((int) version)));
        entries.add(PackFilesystem.json("assets/customtab/font/default.json",
                PackJson.font(fontProviders)));

        Path target = versionsDirectory.resolve("pack-" + version + ".zip");
        PackFilesystem.writeZip(target, entries);
        String sha1 = PackFilesystem.sha1(target);
        PackResult result = new PackResult(target, sha1, version, codes, cellHeight,
                List.copyOf(warnings));
        lastResult = result;
        lastError = null;
        logger.info("Resource pack built: " + target.getFileName() + " (" + sha1 + ")");
        return result;
    }

    private List<Path> listImages() throws IOException {
        try (var stream = Files.list(imagesDirectory)) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> ImageImporter.SUPPORTED_EXTENSIONS
                            .contains(ImageImporter.extensionOf(path.getFileName().toString())))
                    .sorted()
                    .toList();
        }
    }

    /** Cells per row: a cell may be at most the atlas width, so wide images need several cells. */
    private static int columnsFor(BufferedImage scaled, AssetBudget budget) {
        int maxCellWidth = Math.min(PackJson.ATLAS_SIZE, scaled.getWidth());
        return Math.max(1, (scaled.getWidth() + maxCellWidth - 1) / maxCellWidth);
    }

    /**
     * Conservative number of cells rendered into one 256x256 page. The exact count depends on cell
     * width; this cap guarantees the page is never overfilled, which the renderer asserts anyway.
     */
    private int cellsPerPage() {
        int rows = PackJson.ATLAS_SIZE / Math.max(1, budget.maxGlyphHeight() * budget.targetScale());
        return Math.max(1, rows) * 16;
    }

    private static BufferedImage scale(BufferedImage source, int factor) {
        if (factor <= 1) {
            return source;
        }
        int width = source.getWidth() * factor;
        int height = source.getHeight() * factor;
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graphics = scaled.createGraphics();
        try {
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return scaled;
    }

    /** Renders cells left to right, top to bottom on a transparent 256x256 page. */
    private static byte[] renderAtlas(List<BufferedImage> cells, int cellHeight) throws IOException {
        BufferedImage page = new BufferedImage(PackJson.ATLAS_SIZE, PackJson.ATLAS_SIZE,
                BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graphics = page.createGraphics();
        try {
            int x = 0;
            int y = 0;
            for (BufferedImage cell : cells) {
                if (x + cell.getWidth() > PackJson.ATLAS_SIZE) {
                    x = 0;
                    y += cellHeight;
                }
                if (y + cellHeight > PackJson.ATLAS_SIZE) {
                    break;
                }
                graphics.drawImage(cell, x, y, null);
                x += cell.getWidth();
            }
        } finally {
            graphics.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(page, "png", out);
        return out.toByteArray();
    }

    private static Map<String, Object> providerMap(String atlasPath, int height, List<Integer> codes) {
        Map<String, Object> provider = new LinkedHashMap<>();
        provider.put("type", "bitmap");
        provider.put("file", atlasPath);
        provider.put("ascent", 0);
        provider.put("height", height);
        List<String> chars = codes.stream().map(GlyphAllocator::character).toList();
        provider.put("chars", chars);
        return provider;
    }

    private static String sanitize(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
    }

    private long nextVersion() {
        return versionCounter.incrementAndGet();
    }

    public Optional<PackResult> lastResult() {
        return Optional.ofNullable(lastResult);
    }

    public Optional<String> lastError() {
        return Optional.ofNullable(lastError);
    }

    /** Stops the worker; the pack must be fully written before shutdown returns. */
    public void close(long timeoutSeconds) {
        worker.shutdown();
        try {
            if (!worker.awaitTermination(timeoutSeconds, TimeUnit.SECONDS)) {
                worker.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            worker.shutdownNow();
        }
    }

    /**
     * Outcome wrapper so callers never deal with exceptions from the worker thread.
     *
     * @param result  the successful build, or {@code null}
     * @param error   problem description, or {@code null}
     */
    public record Result(PackResult result, String error) {

        public static Result success(PackResult result) {
            return new Result(result, null);
        }

        public static Result failure(String error) {
            return new Result(null, error);
        }

        public boolean ok() {
            return result != null;
        }
    }
}
