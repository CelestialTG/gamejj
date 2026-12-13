package com.customtab.image;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Turns {@code <image:name>} into the glyph characters the client draws.
 *
 * <p>The glyph run depends on the last built pack: until a pack exists (or when a player has not
 * accepted it), rendering falls back to text so the TAB layout stays readable.
 *
 * <p>Animated images (multi-frame GIFs) cycle through their frames on the client side: every frame is
 * a separate glyph run on the atlas, and the renderer picks the run for the current moment. No pack
 * reload and no packet is needed to animate, which is why frames are baked at build time.
 *
 * <p>Threading: read-only snapshot of immutable data, safe to consult from the render path.
 */
public final class GlyphRenderer {

    private final Map<String, List<List<Integer>>> frames;
    private final boolean packAvailable;
    private final long frameMillis;

    /**
     * @param images  image name -> frame glyph runs (one run for a still picture)
     * @param packAvailable whether a pack was built and delivered
     * @param frameMillis how long one animation frame is shown
     */
    public GlyphRenderer(Map<String, List<List<Integer>>> images, boolean packAvailable,
                         long frameMillis) {
        Objects.requireNonNull(images, "images");
        Map<String, List<List<Integer>>> copy = new java.util.LinkedHashMap<>();
        images.forEach((name, runs) -> copy.put(name, runs.stream().map(List::copyOf).toList()));
        this.frames = Map.copyOf(copy);
        this.packAvailable = packAvailable;
        this.frameMillis = Math.max(1, frameMillis);
    }

    public static GlyphRenderer empty() {
        return new GlyphRenderer(Map.of(), false, 100);
    }

    /** True when the image is part of the current pack. */
    public boolean has(String imageName) {
        return packAvailable && frames.containsKey(imageName);
    }

    /**
     * Characters for one image at this moment.
     *
     * @return glyph characters, or empty when the image is unknown or the pack is unavailable
     */
    public Optional<String> glyphsFor(String imageName) {
        if (!has(imageName)) {
            return Optional.empty();
        }
        List<List<Integer>> runs = frames.get(imageName);
        if (runs.isEmpty()) {
            return Optional.empty();
        }
        List<Integer> run = runs.get(frameIndex(runs.size()));
        StringBuilder out = new StringBuilder(run.size());
        for (int codePoint : run) {
            out.appendCodePoint(codePoint);
        }
        return Optional.of(out.toString());
    }

    /** Frames of one image, for diagnostics and for {@code /customtab pack status}. */
    public int frameCount(String imageName) {
        List<List<Integer>> runs = frames.get(imageName);
        return runs == null ? 0 : runs.size();
    }

    /** True when the image has more than one frame. */
    public boolean animated(String imageName) {
        return frameCount(imageName) > 1;
    }

    private int frameIndex(int frameCount) {
        return frameAt(System.currentTimeMillis(), frameCount, frameMillis);
    }

    /**
     * Frame shown at a given instant.
     *
     * <p>Pure and package-visible on purpose: timing logic that can only be tested by sleeping is
     * either flaky or untested, and both are worse than a small static method.
     */
    static int frameAt(long nowMillis, int frameCount, long millisPerFrame) {
        if (frameCount <= 1) {
            return 0;
        }
        long index = (nowMillis / Math.max(1, millisPerFrame)) % frameCount;
        return (int) index;
    }

    /** Names of every image in the current pack, for diagnostics. */
    public List<String> images() {
        return List.copyOf(frames.keySet());
    }
}
