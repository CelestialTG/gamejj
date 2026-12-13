package com.customtab.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    void framesKeepAdminMarkup() {
        String frame = renderer().frame("spin", 0);

        // Frame texts come from the administrator's file and are markup, like any header line.
        assertEquals("<red>1</red>", frame);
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
    void pulseEscapesItsText() {
        AnimationDefinition pulse = new AnimationDefinition("p", AnimationType.PULSE,
                List.of(), "<red>x</red>", List.of(), "#FF0000", "#00FF00", 1, 2);
        AnimationRenderer renderer = new AnimationRenderer(Map.of("p", pulse), new AnimationCache());

        assertEquals("<color:#FF0000>\\<red>x\\</red></color>", renderer.frame("p", 0));
    }

    @Test
    void gradientSweepsColourPerCharacter() {
        AnimationDefinition gradient = new AnimationDefinition("g", AnimationType.GRADIENT,
                List.of(), "AB", List.of("#000000", "#FFFFFF"), "#FFFFFF", "#000000", 1, 2);
        AnimationRenderer renderer = new AnimationRenderer(Map.of("g", gradient), new AnimationCache());

        String first = renderer.frame("g", 0);
        String second = renderer.frame("g", 1);

        assertTrue(first.contains("<color:"), first);
        assertFalse(first.equals(second), "the gradient must move between frames");
        assertEquals(2, first.chars().filter(c -> c == '<').count() / 2, "one tag pair per character run");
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

    @Test
    void typewriterNeverSplitsASurrogatePair() {
        // U+1F600 (emoji) is two UTF-16 units but one visible character.
        String emoji = new String(Character.toChars(0x1F600));
        AnimationDefinition typewriter = new AnimationDefinition("t", AnimationType.TYPEWRITER,
                List.of(), emoji + "x", List.of(), "#FFFFFF", "#000000", 1, 4);
        AnimationRenderer renderer = new AnimationRenderer(Map.of("t", typewriter), new AnimationCache());

        assertEquals("", renderer.frame("t", 0));
        assertEquals(emoji, renderer.frame("t", 1));
        assertEquals(emoji + "x", renderer.frame("t", 2));
    }
}
