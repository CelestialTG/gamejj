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
    void describeReportsTheTotalWithoutFalseAlarms() {
        // The shipped defaults: 5 + 10 + 6 + 3 = 24/s in total, none of them above 10/s on its own.
        List<AnimationDefinition> defaults = List.of(of("moon", 4), of("name", 2),
                of("welcome", 3), of("alert", 6));

        String line = AnimationBudget.describe(defaults, 10);

        assertTrue(line.contains("4 defined"), line);
        assertTrue(line.contains("24 updates/s in total"), line);
        assertFalse(line.contains("above"), "no single animation is over budget: " + line);
    }

    @Test
    void describeNamesABudgetOverrun() {
        String line = AnimationBudget.describe(List.of(of("every-tick", 1)), 10);

        assertTrue(line.contains("1 above 10/s"), line);
    }

    @Test
    void overBudgetListsOffendersWorstFirst() {
        List<AnimationDefinition> used = List.of(of("slow", 4), of("fast", 1), of("mid", 2));

        List<String> offenders = AnimationBudget.overBudget(used, 10);

        // Per animation: only the one above the threshold is reported. 10/s is not "above" 10.
        assertEquals(1, offenders.size(), offenders.toString());
        assertTrue(offenders.get(0).startsWith("fast: 20/s (interval 1)"), offenders.toString());
    }

    @Test
    void withinBudgetListsNothing() {
        assertTrue(AnimationBudget.overBudget(List.of(of("a", 4)), 10).isEmpty());
    }
}
