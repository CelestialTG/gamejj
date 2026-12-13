package com.customtab.image;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
     * @param file source file
     * @return decoded and scaled image within the budget
     * @throws IOException              when the file cannot be read or decoded
     * @throws IllegalArgumentException when the asset breaks the budget
     */
    public BufferedImage load(Path file) throws IOException {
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
        // Dimensions are checked from the header, before decoding: a 20000x20000 PNG compresses to
        // under a megabyte but needs 1.6 GB of heap, and ImageIO.read would allocate it first.
        int[] declared = readDimensions(file);
        if (declared != null) {
            if (declared[0] > budget.maxSourceSize() || declared[1] > budget.maxSourceSize()) {
                throw new IllegalArgumentException(name + " is " + declared[0] + "x" + declared[1]
                        + ", budget side is " + budget.maxSourceSize());
            }
            long pixels = (long) declared[0] * declared[1];
            if (pixels > (long) budget.maxSourceSize() * budget.maxSourceSize()) {
                throw new IllegalArgumentException(name + " has " + pixels
                        + " pixels, budget is " + ((long) budget.maxSourceSize() * budget.maxSourceSize()));
            }
        }
        BufferedImage image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IllegalArgumentException(name + " is not a readable image");
        }
        if (image.getWidth() > budget.maxSourceSize() || image.getHeight() > budget.maxSourceSize()) {
            throw new IllegalArgumentException(name + " is " + image.getWidth() + "x"
                    + image.getHeight() + ", budget side is " + budget.maxSourceSize());
        }
        BufferedImage scaled = scale(image, budget.targetScale());
        if (scaled.getHeight() > budget.maxGlyphHeight()) {
            throw new IllegalArgumentException(name + " would need " + scaled.getHeight()
                    + " px per glyph row after scaling (limit " + budget.maxGlyphHeight()
                    + "); lower target-scale or split the image");
        }
        return scaled;
    }

    /**
     * Reads the width and height from the file header without decoding the image.
     *
     * @return {@code {width, height}}, or {@code null} when the format is not PNG (GIF is decoded by
     *         ImageIO directly; the post-decode checks still apply)
     */
    private static int[] readDimensions(Path file) {
        try (javax.imageio.stream.ImageInputStream stream =
                     javax.imageio.ImageIO.createImageInputStream(file.toFile())) {
            if (stream == null) {
                return null;
            }
            java.util.Iterator<javax.imageio.ImageReader> readers =
                    javax.imageio.ImageIO.getImageReaders(stream);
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
            // A header that cannot be read is not an error here: the decode below reports it.
            return null;
        }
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
