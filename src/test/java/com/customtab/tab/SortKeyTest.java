package com.customtab.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class SortKeyTest {

    @Test
    void higherPrioritySortsFirst() {
        assertTrue(SortKey.of(10, "a").compareTo(SortKey.of(5, "b")) < 0,
                "priority 10 must come before priority 5");
    }

    @Test
    void namesBreakTiesAlphabetically() {
        assertTrue(SortKey.of(1, "alice").compareTo(SortKey.of(1, "bob")) < 0);
    }

    @Test
    void orderingIsStableAcrossNegativePriorities() {
        // Negative priorities are legal in the config; the fixed width keeps the order intact.
        assertTrue(SortKey.of(0, "a").compareTo(SortKey.of(-5, "a")) < 0);
    }

    @Test
    void widthIsFixedSoNineSortsBeforeTen() {
        List<String> keys = new ArrayList<>(List.of(
                SortKey.of(9, "p"), SortKey.of(10, "p"), SortKey.of(100, "p")));
        keys.sort(String::compareTo);

        assertEquals(List.of(SortKey.of(100, "p"), SortKey.of(10, "p"), SortKey.of(9, "p")), keys);
    }

    @Test
    void extremesDoNotOverflow() {
        assertTrue(SortKey.of(Integer.MAX_VALUE, "x").compareTo(SortKey.of(Integer.MIN_VALUE, "x")) < 0);
    }

    @Test
    void keyIsLowerCaseForStableOrdering() {
        assertEquals(SortKey.of(1, "Alice"), SortKey.of(1, "alice"));
    }
}
