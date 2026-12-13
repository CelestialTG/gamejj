package com.customtab.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AnimationRendererTest {

    private static AnimationDefinition frames() {
        return new AnimationDefinition("spin", AnimationType.FRAMES,
                List.of("<red>1</red>", "<red>2</red>"), "", List.of(),
                "#FFFFFF", "#000000", 2, 2);
    }

    private static AnimationRenderer renderer() {
        return new AnimationRenderer(Map.of("spin", frames()), new AnimationCache());
    }

    @Test
    void unknownAnimationReturnsNull() {
        assertNull(renderer().frame("nope", 0));
    }

    @Test
    void framesAreEscapedSoMarkupInFramesStaysLiteral() {
        String frame = renderer().frame("spin", 0);

        // The frame text is escaped: the client sees the literal tag instead of a coloured digit.
        assertEquals("\\<red>1\\</red>", frame);
    }

    @Test
    void sameFrameIsServedFromCache() {
        AnimationRenderer renderer = new AnimationRenderer(
                Map.of("spin", frames()), new AnimationCache());

        String first = renderer.frame("spin", 0);
        String second = renderer.frame("spin", 0);

        assertSame(first, second, "cached instance must be reused");
        assertTrue(renderer.cache().size() >= 1);
    }

    @Test
    void pulseAlternatesColours() {
        AnimationDefinition pulse = new AnimationDefinition("p", AnimationType.PULSE,
                List.of(), "X", List.of(), "#FF0000", "#00FF00", 1, 2);
        AnimationRenderer renderer = new AnimationRenderer(Map.of("p", pulse), new AnimationCache());

        assertEquals("<color:#FF0000>X</color>", renderer.frame("p", 0));
        assertEquals("<color:#00FF00>X</color>", renderer.frame("p", 1));
    }

    @Test
    void gradientUsesRotatingStops() {
        AnimationDefinition gradient = new AnimationDefinition("g", AnimationType.GRADIENT,
                List.of(), "AB", List.of("#111111", "#222222"), "#FFFFFF", "#000000", 1, 2);
        AnimationRenderer renderer = new AnimationRenderer(Map.of("g", gradient), new AnimationCache());

        assertEquals("<gradient:#111111:#222222>AB</gradient>", renderer.frame("g", 0));
        assertEquals("<gradient:#222222:#111111>AB</gradient>", renderer.frame("g", 1));
    }

    @Test
    void typewriterRevealsTextProgressively() {
        AnimationDefinition typewriter = new AnimationDefinition("t", AnimationType.TYPEWRITER,
                List.of(), "abc", List.of(), "#FFFFFF", "#000000", 1, 5);
        AnimationRenderer renderer = new AnimationRenderer(Map.of("t", typewriter), new AnimationCache());

        assertEquals("", renderer.frame("t", 0));
        assertEquals("a", renderer.frame("t", 1));
        assertEquals("abc", renderer.frame("t", 3));
        assertEquals("abc", renderer.frame("t", 4));
    }
}
