package com.customtab.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class GradientTextTest {

    @Test
    void mixHitsBothEnds() {
        assertEquals("#000000", GradientText.mix("#000000", "#FFFFFF", 0.0));
        assertEquals("#FFFFFF", GradientText.mix("#000000", "#FFFFFF", 1.0));
        assertEquals("#808080", GradientText.mix("#000000", "#FFFFFF", 0.5));
    }

    @Test
    void rejectsShortHex() {
        assertThrows(IllegalArgumentException.class, () -> GradientText.normalizeHex("#FFF"));
        assertThrows(IllegalArgumentException.class, () -> GradientText.normalizeHex("red"));
    }

    @Test
    void cyclicColoursEveryCharacter() {
        String markup = GradientText.cyclic("AB", List.of("#000000", "#FFFFFF"), 0);

        assertTrue(markup.startsWith("<color:#000000>A</color>"), markup);
        assertTrue(markup.contains("B</color>"), markup);
    }

    @Test
    void cyclicMovesWithOffset() {
        List<String> stops = List.of("#000000", "#FFFFFF");

        String still = GradientText.cyclic("ABCD", stops, 0);
        String moved = GradientText.cyclic("ABCD", stops, 1);

        assertFalse(still.equals(moved), "a shifted loop must change the colours");
        assertEquals(still.length(), moved.length(), "length stays stable across frames");
    }

    @Test
    void cyclicWrapsOffset() {
        List<String> stops = List.of("#000000", "#FFFFFF");

        assertEquals(GradientText.cyclic("ABCD", stops, 0), GradientText.cyclic("ABCD", stops, 4),
                "offset wraps around the text length");
    }

    @Test
    void cyclicEscapesMarkupInText() {
        String markup = GradientText.cyclic("<b>", List.of("#000000", "#FFFFFF"), 0);

        // Every character gets its own colour run, so the tag is split across runs. The invariant is
        // that after removing the colour tags every remaining '<' is backslash-escaped.
        String withoutColourTags = markup.replaceAll("<color:#[0-9A-F]{6}>", "")
                .replace("</color>", "");
        for (int i = 0; i < withoutColourTags.length(); i++) {
            if (withoutColourTags.charAt(i) == '<') {
                assertTrue(i > 0 && withoutColourTags.charAt(i - 1) == '\\',
                        "unescaped '<' at " + i + " in " + withoutColourTags);
            }
        }
    }

    @Test
    void cyclicKeepsSurrogatePairsWhole() {
        String emoji = new String(Character.toChars(0x1F600));

        String markup = GradientText.cyclic(emoji, List.of("#000000", "#FFFFFF"), 0);

        assertTrue(markup.contains(emoji), "the emoji must survive intact");
    }

    @Test
    void cyclicEmptyTextIsEmpty() {
        assertEquals("", GradientText.cyclic("", List.of("#000000", "#FFFFFF"), 0));
    }

    @Test
    void cyclicNeedsTwoStops() {
        assertThrows(IllegalArgumentException.class,
                () -> GradientText.cyclic("x", List.of("#000000"), 0));
    }
}
