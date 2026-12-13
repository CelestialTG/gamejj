package com.customtab.animation;

import java.util.Objects;

/**
 * Pure frame calculation: which frame is visible for a definition at a given tick.
 *
 * <p>No Bukkit, no clocks, no randomness: the caller passes the server tick, so the same input
 * always yields the same output. That makes the timeline unit-testable and keeps all players on the
 * same server in sync with the same frame.
 */
public final class AnimationTimeline {

    private AnimationTimeline() {
    }

    /**
     * @param definition animation
     * @param serverTick current server tick
     * @return zero-based frame index inside one cycle
     */
    public static int frame(AnimationDefinition definition, long serverTick) {
        Objects.requireNonNull(definition, "definition");
        if (serverTick < 0) {
            serverTick = -serverTick;
        }
        long steps = serverTick / definition.interval();
        return (int) (steps % definition.framesPerCycle());
    }

    /**
     * Typewriter state for a text at a given frame.
     *
     * @param text          full text
     * @param framesPerCycle cycle length, which includes a hold at the end
     * @param frame         frame index
     * @return visible prefix for this frame, never splitting a surrogate pair
     */
    public static String reveal(String text, int framesPerCycle, int frame) {
        Objects.requireNonNull(text, "text");
        int reveal = revealedChars(text, framesPerCycle, frame);
        if (reveal <= 0) {
            return "";
        }
        int length = text.length();
        int count = text.codePointCount(0, length);
        if (reveal >= count) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, reveal));
    }

    /**
     * Typewriter state for a text at a given frame, in visible characters (code points).
     *
     * @param text          full text
     * @param framesPerCycle cycle length, which includes a hold at the end
     * @param frame         frame index
     * @return visible characters so far
     */
    public static int revealedChars(String text, int framesPerCycle, int frame) {
        Objects.requireNonNull(text, "text");
        int length = text.codePointCount(0, text.length());
        if (length == 0) {
            return 0;
        }
        // The cycle length is owned by AnimationConfig (length + TYPEWRITER_HOLD_FRAMES). Deriving the
        // hold here as "cycle - length" meant the two places could disagree; the parser now compares
        // the configured cycle against the text and rejects a mismatch.
        int hold = Math.max(1, framesPerCycle - length);
        if (frame >= length) {
            return frame < length + hold ? length : 0;
        }
        return frame;
    }

    /**
     * Gradient offset for one frame, in characters.
     *
     * @param cycle  loop length in frames
     * @param frame  frame index
     * @param length text length, used so the offset sweeps the whole text once per cycle
     */
    public static int gradientOffset(int cycle, int frame, int length) {
        if (cycle <= 0) {
            return 0;
        }
        return (int) (((long) frame * length) / cycle);
    }

    /** True when the pulse is showing its second colour on this frame. */
    public static boolean pulseOn(int frame) {
        return (frame & 1) == 0;
    }
}
