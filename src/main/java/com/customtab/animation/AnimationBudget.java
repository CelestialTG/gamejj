package com.customtab.animation;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Traffic budget of animations.
 *
 * <p>Every frame change is one more header/footer update for every player who can see the line, so
 * an animation with {@code interval: 1} costs 20 updates per second per player, while
 * {@code interval: 4} costs 5. This class turns the configured intervals into that number so
 * {@code /customtab modules} and the load-time log can show the real cost instead of "it works".
 *
 * <p>Pure math, no server: the same numbers are asserted by unit tests.
 */
public final class AnimationBudget {

    /** Server ticks per second; the tick rate is fixed at 20 on Paper. */
    public static final int TICKS_PER_SECOND = 20;

    /** Default warning threshold: more than this many frame changes per second gets a warning. */
    public static final int DEFAULT_WARN_PER_SECOND = 10;

    private AnimationBudget() {
    }

    /** Frame changes per second for one animation. */
    public static int perSecond(AnimationDefinition definition) {
        return TICKS_PER_SECOND / Math.max(1, definition.interval());
    }

    /** Combined frame changes per second for the animations actually referenced by templates. */
    public static int perSecond(Collection<AnimationDefinition> used) {
        int total = 0;
        for (AnimationDefinition definition : used) {
            total += perSecond(definition);
        }
        return total;
    }

    /**
     * @param used  every defined animation (definitions are cheap, and unused ones cost nothing)
     * @param limit per-animation warning threshold
     * @return human-readable line for diagnostics, always non-empty
     */
    public static String describe(Collection<AnimationDefinition> used, int limit) {
        String base = used.size() + " defined, " + perSecond(used) + " updates/s in total";
        List<String> offenders = overBudget(used, limit);
        if (offenders.isEmpty()) {
            return base;
        }
        return base + " (" + offenders.size() + " above " + limit + "/s; raise interval)";
    }

    /**
     * Animations whose own cost exceeds the limit, worst first.
     *
     * <p>The threshold is per animation on purpose: a server with twenty 5/s animations is still
     * only sending the ones its templates actually reference, while a single {@code interval: 1}
     * line is a real problem and should be named.
     */
    public static List<String> overBudget(Collection<AnimationDefinition> used, int limit) {
        return used.stream()
                .filter(d -> perSecond(d) > limit)
                .sorted((a, b) -> Integer.compare(perSecond(b), perSecond(a)))
                .map(d -> String.format(Locale.ROOT, "%s: %d/s (interval %d)",
                        d.id(), perSecond(d), d.interval()))
                .toList();
    }
}
