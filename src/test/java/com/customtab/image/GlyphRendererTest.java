package com.customtab.image;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class GlyphRendererTest {

    private static final List<Integer> FRAME_A = List.of(0xE100, 0xE101);
    private static final List<Integer> FRAME_B = List.of(0xE102, 0xE103);

    private static GlyphRenderer animated(long frameMillis) {
        return new GlyphRenderer(Map.of("logo", List.of(FRAME_A, FRAME_B)), true, frameMillis);
    }

    @Test
    void stillImageAlwaysReturnsTheSameRun() {
        GlyphRenderer renderer = new GlyphRenderer(Map.of("logo", List.of(FRAME_A)), true, 1);

        String first = renderer.glyphsFor("logo").orElseThrow();
        String second = renderer.glyphsFor("logo").orElseThrow();

        assertEquals(first, second);
        assertEquals(1, renderer.frameCount("logo"));
        assertFalse(renderer.animated("logo"));
    }

    @Test
    void frameSelectionIsDeterministic() {
        // Pure timing logic: no sleeping, no flakiness.
        assertEquals(0, GlyphRenderer.frameAt(0, 3, 100));
        assertEquals(1, GlyphRenderer.frameAt(100, 3, 100));
        assertEquals(2, GlyphRenderer.frameAt(250, 3, 100));
        assertEquals(0, GlyphRenderer.frameAt(300, 3, 100), "the cycle wraps around");
        assertEquals(0, GlyphRenderer.frameAt(999, 1, 100), "a still image never changes frame");
        assertEquals(0, GlyphRenderer.frameAt(123_456, 0, 100), "no frames means no index");
    }

    @Test
    void animatedImageReportsItsFrames() {
        GlyphRenderer renderer = animated(100);

        assertEquals(2, renderer.frameCount("logo"));
        assertTrue(renderer.animated("logo"));
        assertTrue(renderer.glyphsFor("logo").isPresent());
    }

    @Test
    void unknownImageHasNoGlyphs() {
        GlyphRenderer renderer = animated(100);

        assertTrue(renderer.glyphsFor("missing").isEmpty());
        assertFalse(renderer.has("missing"));
    }

    @Test
    void unavailablePackFallsBackToText() {
        GlyphRenderer renderer = new GlyphRenderer(
                Map.of("logo", List.of(FRAME_A)), false, 100);

        assertTrue(renderer.glyphsFor("logo").isEmpty(),
                "no pack means the caller must render the text fallback");
    }

    @Test
    void frameRunIsTheWholeGlyphString() {
        GlyphRenderer renderer = new GlyphRenderer(Map.of("logo", List.of(FRAME_A)), true, 100);

        String glyphs = renderer.glyphsFor("logo").orElseThrow();

        assertEquals(2, glyphs.codePointCount(0, glyphs.length()));
        assertEquals(0xE100, glyphs.codePointAt(0));
    }

    @Test
    void imagesListsEveryKnownName() {
        GlyphRenderer renderer = new GlyphRenderer(
                Map.of("logo", List.of(FRAME_A), "banner", List.of(FRAME_B)), true, 100);

        assertEquals(List.of("banner", "logo").stream().sorted().toList(),
                renderer.images().stream().sorted().toList());
    }
}
