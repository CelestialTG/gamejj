package com.customtab.image;

/**
 * Hard limits applied at import time and to generated packs.
 *
 * <p>Minecraft clients impose real limits on bitmap fonts and on how much glyph space the pack may
 * consume. Rather than discovering them as broken visuals in production, the engine refuses
 * assets that break the budget with an explicit error the admin can act on.
 *
 * @param maxSourceBytes      largest source image file accepted, in bytes
 * @param maxSourceSize       largest source image side, in pixels
 * @param maxGlyphHeight      tallest single glyph, in pixels (client limit is 256)
 * @param maxGlyphWidth       widest single glyph, in pixels; also the display width of one cell
 * @param maxGlyphsPerImage   hard cap on glyphs generated for one image
 * @param maxGlyphsTotal      hard cap on glyphs for the whole pack (Unicode PUA space headroom)
 * @param atlasPageSize       side length of one atlas PNG page, in pixels
 * @param targetScale         display scale: every source pixel becomes this many output pixels
 * @param maxFrames           hard cap on animation frames taken from one GIF
 */
public record AssetBudget(
        long maxSourceBytes,
        int maxSourceSize,
        int maxGlyphHeight,
        int maxGlyphWidth,
        int maxGlyphsPerImage,
        int maxGlyphsTotal,
        int atlasPageSize,
        int targetScale,
        int maxFrames) {

    public static final AssetBudget DEFAULT = new AssetBudget(
            8L * 1024 * 1024,
            2048,
            64,
            64,
            4000,
            6000,
            2048,
            2,
            16);

    public AssetBudget {
        if (maxSourceBytes <= 0 || maxSourceSize <= 0 || maxGlyphHeight <= 0 || maxGlyphWidth <= 0
                || maxGlyphsPerImage <= 0 || maxGlyphsTotal <= 0 || atlasPageSize <= 0
                || targetScale <= 0 || maxFrames <= 0) {
            throw new IllegalArgumentException("all budget limits must be positive");
        }
        // Client hard limit: a bitmap glyph taller than 256 px is not addressable.
        if (maxGlyphHeight > 256) {
            throw new IllegalArgumentException("maxGlyphHeight must be <= 256 (client limit)");
        }
        if (maxGlyphWidth > 256) {
            throw new IllegalArgumentException("maxGlyphWidth must be <= 256 (client limit)");
        }
        if (maxFrames > 64) {
            throw new IllegalArgumentException("maxFrames must be <= 64");
        }
        if (atlasPageSize > 8192) {
            throw new IllegalArgumentException("atlasPageSize must be <= 8192");
        }
    }
}
