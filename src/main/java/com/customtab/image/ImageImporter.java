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
