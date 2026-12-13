package com.customtab.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class AnimationBudgetTest {

    private static AnimationDefinition of(String id, int interval) {
        return new AnimationDefinition(id, AnimationType.PULSE, List.of(), "x", List.of(),
                "#FFFFFF", "#000000", Math.max(1, interval), 2);
    }

    @Test
    void costIsTicksDividedByInterval() {
        assertEquals(20, AnimationBudget.perSecond(of("a", 1)));
        assertEquals(10, AnimationBudget.perSecond(of("a", 2)));
        assertEquals(5, AnimationBudget.perSecond(of("a", 4)));
        assertEquals(3, AnimationBudget.perSecond(of("a", 6)), "integer division, never rounded up");
    }

    @Test
    void costsAddUp() {
        List<AnimationDefinition> used = List.of(of("a", 2), of("b", 4));

        assertEquals(15, AnimationBudget.perSecond(used));
    }

    @Test
    void describeFlagsAbudgetOverrun() {
        String quiet = AnimationBudget.describe(List.of(of("a", 4)), 10);
        String loud = AnimationBudget.describe(List.of(of("a", 1)), 10);

        assertTrue(quiet.contains("5 updates/s"), quiet);
        assertFalse(quiet.contains("above"), quiet);
        assertTrue(loud.contains("above the 10/s budget"), loud);
    }

    @Test
    void overBudgetListsOffendersWorstFirst() {
        List<AnimationDefinition> used = List.of(of("slow", 4), of("fast", 1), of("mid", 2));

        List<String> offenders = AnimationBudget.overBudget(used, 10);

        // The list is "everything that contributes to an overrun", worst first: 20 + 10 + 5 = 35/s.
        assertEquals(3, offenders.size());
        assertTrue(offenders.get(0).startsWith("fast: 20/s"), offenders.toString());
        assertTrue(offenders.get(1).startsWith("mid: 10/s"), offenders.toString());
        assertTrue(offenders.get(2).startsWith("slow: 5/s"), offenders.toString());
    }

    @Test
    void withinBudgetListsNothing() {
        assertTrue(AnimationBudget.overBudget(List.of(of("a", 4)), 10).isEmpty());
    }
}
