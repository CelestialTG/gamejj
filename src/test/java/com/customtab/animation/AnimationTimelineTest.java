package com.customtab.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class AnimationTimelineTest {

    private static AnimationDefinition frames(int interval, int cycle) {
        return new AnimationDefinition("t", AnimationType.FRAMES,
                List.of("a", "b", "c", "d"), "", List.of(), "#FFFFFF", "#000000", interval, cycle);
    }

    @Test
    void frameAdvancesEveryInterval() {
        AnimationDefinition definition = frames(2, 4);

        assertEquals(0, AnimationTimeline.frame(definition, 0));
        assertEquals(0, AnimationTimeline.frame(definition, 1));
        assertEquals(1, AnimationTimeline.frame(definition, 2));
        assertEquals(1, AnimationTimeline.frame(definition, 3));
        assertEquals(2, AnimationTimeline.frame(definition, 4));
    }

    @Test
    void frameLoopsAfterCycle() {
        AnimationDefinition definition = frames(2, 4);

        assertEquals(0, AnimationTimeline.frame(definition, 8));
        assertEquals(1, AnimationTimeline.frame(definition, 10));
    }

    @Test
    void negativeTickIsHandled() {
        assertEquals(1, AnimationTimeline.frame(frames(2, 4), -2));
    }

    @Test
    void revealReturnsAPrefixAndNeverSplitsSurrogates() {
        String emoji = new String(Character.toChars(0x1F600));

        assertEquals("", AnimationTimeline.reveal(emoji + "xy", 4, 0));
        assertEquals(emoji, AnimationTimeline.reveal(emoji + "xy", 4, 1));
        assertEquals(emoji + "x", AnimationTimeline.reveal(emoji + "xy", 4, 2));
        // 3 visible characters + 1 hold frame: the full text shows on frame 3, restarts on 4.
        assertEquals(emoji + "xy", AnimationTimeline.reveal(emoji + "xy", 4, 3));
        assertEquals("", AnimationTimeline.reveal(emoji + "xy", 4, 4));
    }

    @Test
    void typewriterCountsVisibleCharacters() {
        String emoji = new String(Character.toChars(0x1F600));

        // Two code points, so the cycle is 4 (2 reveal + 2 hold), not 5. At the last reveal frame
        // the whole text is visible, and the count stays in visible characters.
        assertEquals(2, AnimationTimeline.revealedChars(emoji + "x", 4, 3));
        assertEquals(0, AnimationTimeline.revealedChars(emoji + "x", 4, 4));
    }

    @Test
    void typewriterRevealsThenHoldsThenRestarts() {
        String text = "abcd";        // length 4
        int cycle = 6;               // 4 reveal + 2 hold

        assertEquals(1, AnimationTimeline.revealedChars(text, cycle, 1));
        assertEquals(4, AnimationTimeline.revealedChars(text, cycle, 4));
        assertEquals(4, AnimationTimeline.revealedChars(text, cycle, 5));
        assertEquals(0, AnimationTimeline.revealedChars(text, cycle, 6));
    }

    @Test
    void typewriterCycleIsTextLengthPlusHold() {
        // AnimationConfig builds the cycle as "visible characters + TYPEWRITER_HOLD_FRAMES"; the
        // timeline derives the hold from the same cycle, so the two must agree.
        int visible = 4;
        int cycle = visible + AnimationDefinition.TYPEWRITER_HOLD_FRAMES;

        assertEquals(4, AnimationTimeline.revealedChars("abcd", cycle, 4), "full text on the last reveal");
        assertEquals(4, AnimationTimeline.revealedChars("abcd", cycle, 5), "still holding");
        assertEquals(0, AnimationTimeline.revealedChars("abcd", cycle, cycle), "cycle restarts");
    }

    @Test
    void gradientOffsetSweepsTextLength() {
        assertEquals(0, AnimationTimeline.gradientOffset(24, 0, 12));
        assertEquals(12, AnimationTimeline.gradientOffset(24, 24, 12));
        assertEquals(6, AnimationTimeline.gradientOffset(24, 12, 12));
    }

    @Test
    void pulseAlternatesEachFrame() {
        assertTrue(AnimationTimeline.pulseOn(0));
        assertFalse(AnimationTimeline.pulseOn(1));
        assertTrue(AnimationTimeline.pulseOn(2));
    }
}
