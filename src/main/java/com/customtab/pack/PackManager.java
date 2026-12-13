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
import java.util.function.Consumer;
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
 *   <li>list supported images and validate each against the budget (including post-scale height);</li>
 *   <li>allocate PUA code points per image, honouring the per-image cap;</li>
 *   <li>cut each scaled image into a sprite sheet of cells that fit a 256 px atlas row;</li>
 *   <li>render one atlas PNG per image, plus a bitmap provider whose rows mirror the sheet rows;</li>
 *   <li>write {@code pack.mcmeta}, the font JSON and the atlases into a ZIP, hash it, publish it
 *       atomically as {@code resourcepack/versions/pack-<version>.zip}.</li>
 * </ol>
 *
 * <p>Nothing is silently dropped: an image that does not fit the budget fails the build with a
 * message naming the image and the limit.
 *
 * <p>Glyph codes are deterministic for a given image set, so repeated builds produce stable packs
 * and clients do not re-download identical content.
 */
public final class PackManager {

    /** Vanilla atlas page size. */
    private static final int ATLAS = PackJson.ATLAS_SIZE;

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
    private final PackVersions versions;

    private volatile PackResult lastResult;
    private volatile String lastError;

    public PackManager(Path pluginDirectory, AssetBudget budget, Logger logger) {
        this.imagesDirectory = Objects.requireNonNull(pluginDirectory, "pluginDirectory").resolve("images");
        this.versionsDirectory = pluginDirectory.resolve("resourcepack").resolve("versions");
        this.budget = Objects.requireNonNull(budget, "budget");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.importer = new ImageImporter(budget);
        // Version numbers must survive a restart: a rebuild after restart continues the sequence
        // instead of overwriting pack-1.zip, so clients see a new hash and re-download.
        this.versions = new PackVersions(versionsDirectory, PackVersions.DEFAULT_KEEP, logger);
    }

    public Path imagesDirectory() {
        return imagesDirectory;
    }

    /** Runs a full build on the worker thread; the callback runs on the worker too. */
    public void buildAsync(Consumer<Result> callback) {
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

    /** Synchronous build, for tests and for finalisation during shutdown. */
    public PackResult build() throws IOException {
        Files.createDirectories(imagesDirectory);
        List<Path> sources = listImages();
        if (sources.isEmpty()) {
            throw new IllegalStateException("no images found in " + imagesDirectory);
        }

        Map<String, List<BufferedImage>> scaled = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        for (Path source : sources) {
            String name = ImageImporter.baseName(source.getFileName().toString());
            if (scaled.containsKey(name)) {
                throw new IllegalStateException("duplicate image name '" + name
                        + "' (for example logo.png and logo.gif)");
            }
            List<BufferedImage> frames = importer.loadFrames(source, budget.maxFrames());
            scaled.put(name, frames);
        }

        Map<String, Integer> cellCounts = new LinkedHashMap<>();
        for (Map.Entry<String, List<BufferedImage>> entry : scaled.entrySet()) {
            // Every frame must have the same width, otherwise the glyph run lengths differ and the
            // animation would jump; the first frame defines the shape.
            int cells = ImageSplitter.cellCount(entry.getValue().get(0), budget.maxGlyphWidth());
            if (cells > budget.maxGlyphsPerImage()) {
                throw new IllegalStateException("image '" + entry.getKey() + "' needs " + cells
                        + " glyphs, per-image limit is " + budget.maxGlyphsPerImage()
                        + "; scale it down or raise resource-pack.assets.max-glyphs-per-image");
            }
            cellCounts.put(entry.getKey(), cells);
        }
        // Each frame needs its own codes: a frame is a separate image on the atlas, so the total is
        // frames x cells and the allocator must see the real demand.
        Map<String, Integer> totalCells = new LinkedHashMap<>();
        for (Map.Entry<String, List<BufferedImage>> entry : scaled.entrySet()) {
            totalCells.put(entry.getKey(),
                    cellCounts.get(entry.getKey()) * entry.getValue().size());
        }
        Map<String, List<Integer>> codes = GlyphAllocator.allocate(totalCells,
                GlyphAllocator.FIRST_CODE_POINT, budget.maxGlyphsTotal());

        List<PackFilesystem.Entry> entries = new ArrayList<>();
        List<Map<String, Object>> fontProviders = new ArrayList<>();
        int atlasCount = 0;

        // image name -> one glyph run per frame. A still image has exactly one run, so the render
        // path is identical for both cases and only the frame index differs.
        Map<String, List<List<Integer>>> frameCodes = new LinkedHashMap<>();
        for (Map.Entry<String, List<BufferedImage>> entry : scaled.entrySet()) {
            String name = entry.getKey();
            List<BufferedImage> frames = entry.getValue();
            List<List<Integer>> runs = new ArrayList<>(frames.size());
            List<Integer> imageCodes = codes.get(name);
            int perFrame = cellCounts.get(name);
            int frameIndex = 0;
            for (BufferedImage image : frames) {
                // Frames are numbered on the atlas: frame 2 of image "logo" is page logo_f2_0.png.
                // Each frame carries the same number of cells, so its slice is fixed-width.
                int from = frameIndex * perFrame;
                int to = Math.min(from + perFrame, imageCodes.size());
                if (from >= to) {
                    break;
                }
                List<Integer> frameGlyphs = new ArrayList<>(to - from);
                List<ImageSplitter.Row> sheet = ImageSplitter.sheet(image, ATLAS,
                        budget.maxGlyphHeight(), budget.maxGlyphWidth());
                int pageIndex = 0;
                int codeIndex = 0;
                for (ImageSplitter.Row row : sheet) {
                    int rowFrom = codeIndex;
                    int rowTo = Math.min(codeIndex + row.cells().size(),
                            to - from);
                    if (rowTo <= rowFrom) {
                        break;
                    }
                    List<Integer> rowCodes = imageCodes.subList(from + rowFrom, from + rowTo);
                    String texture = "assets/customtab/textures/font/" + sanitize(name)
                            + (frames.size() > 1 ? "_f" + frameIndex : "") + "_" + pageIndex + ".png";
                    byte[] atlas = renderAtlas(row, image.getHeight());
                    if (atlas.length == 0) {
                        throw new IllegalStateException("atlas for '" + name + "' frame " + frameIndex
                                + " row " + pageIndex + " does not fit a " + ATLAS + " px page");
                    }
                    entries.add(new PackFilesystem.Entry(texture, atlas));
                    fontProviders.add(PackJson.provider(
                            "customtab:font/" + sanitize(name)
                                    + (frames.size() > 1 ? "_f" + frameIndex : "") + "_" + pageIndex
                                    + ".png",
                            0, image.getHeight(), List.of(rowCodes)));
                    frameGlyphs.addAll(rowCodes);
                    pageIndex++;
                    atlasCount++;
                    codeIndex = rowTo;
                }
                if (frameGlyphs.size() < perFrame) {
                    warnings.add("image '" + name + "' frame " + frameIndex + " exposes "
                            + frameGlyphs.size() + " of " + perFrame + " glyphs");
                }
                runs.add(List.copyOf(frameGlyphs));
                frameIndex++;
            }
            frameCodes.put(name, List.copyOf(runs));
        }

        long version = nextVersion();
        entries.add(PackFilesystem.json("pack.mcmeta", PackJson.packMeta((int) version)));
        entries.add(PackFilesystem.json("assets/customtab/font/default.json",
                PackJson.font(fontProviders)));

        Path target = versionsDirectory.resolve("pack-" + version + ".zip");
        PackFilesystem.writeZip(target, entries);
        String sha1 = PackFilesystem.sha1(target);
        PackResult result = new PackResult(target, sha1, version, codes,
                maxCellHeight(scaled), List.copyOf(warnings), frameCodes);
        versions.published(new PackVersion(version, target, sha1, Files.size(target)));
        lastResult = result;
        lastError = null;
        logger.info("Resource pack built: " + target.getFileName() + " (" + sha1
                + ", " + codes.size() + " images, " + atlasCount + " atlases)");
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

    private static int maxCellHeight(Map<String, List<BufferedImage>> scaled) {
        return scaled.values().stream().flatMap(List::stream).mapToInt(BufferedImage::getHeight)
                .max().orElse(0);
    }

    /**
     * Renders one sprite-sheet row onto a transparent 256x256 page.
     *
     * @return PNG bytes, or an empty array when the row does not fit the page (over-wide cells)
     */
    private static byte[] renderAtlas(ImageSplitter.Row row, int cellHeight) throws IOException {
        if (row.width() > ATLAS || cellHeight > ATLAS || row.cells().isEmpty()) {
            return new byte[0];
        }
        BufferedImage page = new BufferedImage(ATLAS, ATLAS, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graphics = page.createGraphics();
        try {
            int x = 0;
            for (BufferedImage cell : row.cells()) {
                graphics.drawImage(cell, x, 0, null);
                x += cell.getWidth();
            }
        } finally {
            graphics.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!ImageIO.write(page, "png", out)) {
            // ImageIO returns false when no writer matches the format; without this the build would
            // silently ship an empty texture and every glyph would be invisible in game.
            throw new IOException("no PNG writer is available in this JVM");
        }
        return out.toByteArray();
    }

    private static String sanitize(String name) {
        String cleaned = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        return cleaned.isEmpty() ? "image" : cleaned;
    }

    private long nextVersion() {
        return versions.nextVersion();
    }

    /** Published pack history, newest first. */
    public PackVersions versions() {
        return versions;
    }

    public Optional<PackResult> lastResult() {
        return Optional.ofNullable(lastResult);
    }

    public Optional<String> lastError() {
        return Optional.ofNullable(lastError);
    }

    /** Stops the worker; a build in progress is finished or abandoned within the timeout. */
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
     * @param result the successful build, or {@code null}
     * @param error  problem description, or {@code null}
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
