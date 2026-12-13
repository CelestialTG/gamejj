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
 * The importer never trusts file extensions alone; the image is decoded and its real dimensions
 * are the source of truth.
 */
public final class ImageImporter {

    public static final Set<String> SUPPORTED_EXTENSIONS = Set.of("png", "gif");

    private final AssetBudget budget;

    public ImageImporter(AssetBudget budget) {
        this.budget = budget;
    }

    /**
     * @param file source file
     * @return decoded image, guaranteed within the budget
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
        if (image.getHeight() > budget.maxGlyphHeight()) {
            throw new IllegalArgumentException(name + " is " + image.getHeight()
                    + " px tall; a glyph row cannot exceed " + budget.maxGlyphHeight()
                    + " px (split the image manually)");
        }
        return image;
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
