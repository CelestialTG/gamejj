package com.customtab.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AnimationConfigTest {

    @Test
    void parsesAllFourTypes() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("moon", Map.of("type", "FRAMES", "interval", 4, "frames", List.of("A", "B")));
        raw.put("name", Map.of("type", "GRADIENT", "text", "X", "colors", List.of("#111111", "#222222")));
        raw.put("welcome", Map.of("type", "TYPEWRITER", "text", "hi"));
        raw.put("alert", Map.of("type", "PULSE", "text", "!", "color-a", "#FF0000", "color-b", "#00FF00"));

        Map<String, AnimationDefinition> parsed = AnimationConfig.parse(raw);

        assertEquals(4, parsed.size());
        assertEquals(2, parsed.get("moon").framesPerCycle());
        assertEquals(2, parsed.get("name").framesPerCycle(), "gradient cycle is 2 frames per character");
        assertEquals(4, parsed.get("welcome").framesPerCycle(), "2 chars + 2 hold frames");
        assertEquals(2, parsed.get("alert").framesPerCycle());
    }

    @Test
    void rejectsUnknownType() {
        Map<String, Object> raw = Map.of("x", Map.of("type", "TELEPORT", "text", "a"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AnimationConfig.parse(raw));
        assertTrue(e.getMessage().contains("animations.x.type"), e.getMessage());
    }

    @Test
    void rejectsEmptyFrames() {
        Map<String, Object> raw = Map.of("x", Map.of("type", "FRAMES", "frames", List.of()));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AnimationConfig.parse(raw));
        assertTrue(e.getMessage().contains("at least one frame"), e.getMessage());
    }

    @Test
    void rejectsBadColour() {
        Map<String, Object> raw = Map.of("x", Map.of("type", "GRADIENT", "text", "a",
                "colors", List.of("red", "#00FF00")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AnimationConfig.parse(raw));
        assertTrue(e.getMessage().contains("invalid color"), e.getMessage());
    }

    @Test
    void rejectsTooManyFrames() {
        Map<String, Object> raw = Map.of("x", Map.of("type", "FRAMES", "max-frames", 3,
                "frames", List.of("1", "2", "3", "4")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AnimationConfig.parse(raw));
        assertTrue(e.getMessage().contains("limit is 3"), e.getMessage());
    }

    @Test
    void acceptsDashedIds() {
        Map<String, Object> raw = Map.of("server-name", Map.of("type", "PULSE", "text", "x",
                "color-a", "#111111", "color-b", "#222222"));

        assertEquals(1, AnimationConfig.parse(raw).size());
    }

    @Test
    void rejectsIdsThatTemplatesCannotAddress() {
        Map<String, Object> raw = Map.of("moon!", Map.of("type", "PULSE", "text", "x",
                "color-a", "#111111", "color-b", "#222222"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AnimationConfig.parse(raw));
        assertTrue(e.getMessage().contains("addressable"), e.getMessage());
    }

    @Test
    void reservesTheEnabledKey() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("enabled", false);
        raw.put("moon", Map.of("type", "PULSE", "text", "x",
                "color-a", "#111111", "color-b", "#222222"));

        assertEquals(1, AnimationConfig.parse(raw).size(), "`enabled` is a switch, not an animation");
    }

    @Test
    void rejectsMaxFramesBelowOne() {
        Map<String, Object> raw = Map.of("x", Map.of("type", "FRAMES", "max-frames", 0,
                "frames", List.of("a")));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AnimationConfig.parse(raw));
        assertTrue(e.getMessage().contains("max-frames must be >= 1"), e.getMessage());
    }

    @Test
    void rejectsInvisiblePulse() {
        Map<String, Object> raw = Map.of("x", Map.of("type", "PULSE", "text", "x",
                "color-a", "#123456", "color-b", "#123456"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AnimationConfig.parse(raw));
        assertTrue(e.getMessage().contains("will not be visible"), e.getMessage());
    }

    @Test
    void collectsProblemsFromSeveralAnimations() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("a", Map.of("type", "FRAMES", "frames", List.of()));
        raw.put("b", Map.of("type", "PULSE", "text", "x", "color-a", "nope"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> AnimationConfig.parse(raw));
        assertTrue(e.getMessage().contains("animations.a"), e.getMessage());
        assertTrue(e.getMessage().contains("animations.b"), e.getMessage());
    }
}
