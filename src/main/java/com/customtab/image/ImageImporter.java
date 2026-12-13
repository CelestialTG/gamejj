package com.customtab.image;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.imageio.ImageIO;

/**
 * Validates and decodes a source image against the {@link AssetBudget}.
 *
 * <p>Blocking IO + image decoding: server thread forbidden, call from a worker.
 * File extensions are not trusted: the image is decoded and its real dimensions are the source of
 * truth. Height is checked <em>after</em> scaling, because the scale factor multiplies pixels and a
 * source that looks safe can still produce an over-tall glyph.
 */
public final class ImageImporter {

    public static final Set<String> SUPPORTED_EXTENSIONS = Set.of("png", "gif");

    private final AssetBudget budget;

    public ImageImporter(AssetBudget budget) {
        this.budget = budget;
    }

    /**
     * Loads one image (the first frame of an animation) under the budget.
     *
     * @param file source file
     * @return decoded and scaled image within the budget
     * @throws IOException              when the file cannot be read or decoded
     * @throws IllegalArgumentException when the type, size or scaled height is outside the budget
     */
    public BufferedImage load(Path file) throws IOException {
        return loadFrames(file, 1).get(0);
    }

    /**
     * All frames of an animated image, or a single frame for a static one.
     *
     * <p>Why frames are separate images: a bitmap font draws one glyph per cell, so an animation is
     * a list of glyph runs that the renderer cycles through — no pack reload is needed, which is the
     * whole point of {@code <image:logo>} animating without re-sending a ZIP.
     *
     * <p>Limits are applied per frame before decoding, exactly like {@link #load(Path)}: a GIF whose
     * logical screen is huge must not be decoded first and rejected later.
     *
     * @param maxFrames hard cap; any frames beyond it are dropped
     * @return decoded, scaled frames in display order (never empty)
     */
    public List<BufferedImage> loadFrames(Path file, int maxFrames) throws IOException {
        String name = file.getFileName().toString();
        String extension = extensionOf(name);
        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("unsupported image type '." + extension
                    + "' for " + name + " (supported: png, gif)");
        }
        long size = Files.size(file);
        if (size > budget.maxSourceBytes()) {
            throw new IllegalArgumentException(name + " is " + size + " bytes, budget is "
                    + budget.maxSourceBytes());
        }
        int[] declared = readDimensions(file);
        if (declared != null) {
            if (declared[0] > budget.maxSourceSize() || declared[1] > budget.maxSourceSize()) {
                throw new IllegalArgumentException(name + " is " + declared[0] + "x" + declared[1]
                        + ", budget side is " + budget.maxSourceSize());
            }
            long pixels = (long) declared[0] * declared[1];
            if (pixels > (long) budget.maxSourceSize() * budget.maxSourceSize()) {
                throw new IllegalArgumentException(name + " has " + pixels + " pixels, budget is "
                        + ((long) budget.maxSourceSize() * budget.maxSourceSize()));
            }
        }
        List<BufferedImage> frames = new ArrayList<>();
        try (javax.imageio.stream.ImageInputStream stream =
                     javax.imageio.ImageIO.createImageInputStream(file.toFile())) {
            if (stream == null) {
                throw new IllegalArgumentException(name + " is not a readable image");
            }
            java.util.Iterator<javax.imageio.ImageReader> readers =
                    javax.imageio.ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException(name + " is not a readable image");
            }
            javax.imageio.ImageReader reader = readers.next();
            try {
                reader.setInput(stream, false, false);
                int count = 1;
                try {
                    count = Math.max(1, reader.getNumImages(true));
                } catch (IOException | RuntimeException e) {
                    // A reader that cannot count frames is treated as single-frame, not fatal.
                    count = 1;
                }
                int limit = Math.min(count, Math.max(1, maxFrames));
                for (int frame = 0; frame < limit; frame++) {
                    BufferedImage image = reader.read(frame);
                    if (image == null) {
                        break;
                    }
                    BufferedImage normalized = image.getType() == BufferedImage.TYPE_INT_ARGB
                            ? image : toArgb(image);
                    BufferedImage scaled = scale(normalized, budget.targetScale());
                    if (scaled.getHeight() > budget.maxGlyphHeight()) {
                        throw new IllegalArgumentException(name + " would need " + scaled.getHeight()
                                + " px per glyph row after scaling (limit " + budget.maxGlyphHeight()
                                + "); lower target-scale or split the image");
                    }
                    frames.add(scaled);
                }
            } finally {
                reader.dispose();
            }
        }
        if (frames.isEmpty()) {
            throw new IllegalArgumentException(name + " is not a readable image");
        }
        return List.copyOf(frames);
    }

    /**
     * Reads width and height from the file header without decoding the image.
     *
     * <p>This is the guard that makes the size budget meaningful: a 6000x6000 PNG compresses into a
     * couple of hundred kilobytes but needs well over a gigabyte of heap once decoded, so checking
     * after {@code ImageIO.read} would be checking after the damage is done.
     *
     * @return {@code {width, height}}, or {@code null} when the header cannot be read (the decode
     *         below then reports an unreadable image)
     */
    private static int[] readDimensions(Path file) {
        try (javax.imageio.stream.ImageInputStream stream = ImageIO.createImageInputStream(file.toFile())) {
            if (stream == null) {
                return null;
            }
            java.util.Iterator<javax.imageio.ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                return null;
            }
            javax.imageio.ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                return new int[] {reader.getWidth(0), reader.getHeight(0)};
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Converts any image type to ARGB, so cells keep transparency and never depend on the source. */
    private static BufferedImage toArgb(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D graphics = copy.createGraphics();
        try {
            graphics.drawImage(source, 0, 0, null);
        } finally {
            graphics.dispose();
        }
        return copy;
    }

    /** Nearest-neighbour scaling: exact pixels, no blur on pixel art. */
    public static BufferedImage scale(BufferedImage source, int factor) {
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

    public static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? fileName : fileName.substring(0, dot);
    }
}
