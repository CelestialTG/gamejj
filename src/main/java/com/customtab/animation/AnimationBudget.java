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
     * @param used  animations referenced by templates
     * @param limit warning threshold
     * @return human-readable line for diagnostics, always non-empty
     */
    public static String describe(Collection<AnimationDefinition> used, int limit) {
        int total = perSecond(used);
        String base = used.size() + " active, " + total + " updates/s";
        if (total > limit) {
            return base + " (above the " + limit + "/s budget; raise interval to reduce traffic)";
        }
        return base;
    }

    /** Animations that would push the budget over the limit, with their own cost. */
    public static List<String> overBudget(Collection<AnimationDefinition> used, int limit) {
        int total = perSecond(used);
        if (total <= limit) {
            return List.of();
        }
        return used.stream()
                .sorted((a, b) -> Integer.compare(perSecond(b), perSecond(a)))
                .map(d -> String.format(Locale.ROOT, "%s: %d/s (interval %d)",
                        d.id(), perSecond(d), d.interval()))
                .toList();
    }
}
