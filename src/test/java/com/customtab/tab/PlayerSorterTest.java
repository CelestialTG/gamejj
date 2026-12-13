package com.customtab.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PlayerSorterTest {

    @Test
    void higherPrioritySortsFirst() {
        String owner = PlayerSorter.sortKey(100, "zoe");
        String player = PlayerSorter.sortKey(10, "adam");

        assertTrue(owner.compareTo(player) < 0, "owner key must sort before player key");
    }

    @Test
    void keyIsFixedWidth() {
        assertEquals(PlayerSorter.sortKey(100, "a").length(), PlayerSorter.sortKey(10, "b").length());
    }

    @Test
    void sortsNamesCaseInsensitivelyWithinGroup() {
        List<String> sorted = PlayerSorter.sorted(List.of(
                PlayerSorter.sortKey(10, "Zoe"),
                PlayerSorter.sortKey(10, "adam")));

        assertEquals(PlayerSorter.sortKey(10, "adam"), sorted.get(0));
        assertEquals(PlayerSorter.sortKey(10, "Zoe"), sorted.get(1));
    }
}
