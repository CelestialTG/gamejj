package com.customtab.tab;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Computes the sort key for a player in the TAB list.
 *
 * <p>Minecraft sorts player-list entries by team name first and then by profile name, and the
 * server cannot force a different order without packets. So the key is a fixed-width prefix that
 * encodes the group priority followed by the name: {@code 1000_owner_...}.
 *
 * <p>Key anatomy: {@code <priority, 4 digits><underscore><name, lower-case>}. Higher priority
 * sorts first, so the numeric weight is inverted with {@link Integer#MAX_VALUE}.
 */
public final class PlayerSorter {

    private static final int PRIORITY_DIGITS = 4;

    private PlayerSorter() {
    }

    /**
     * @param groupPriority group weight (higher = closer to the top of the list)
     * @param playerName    the player's name; used as the tie-breaker
     * @return a stable, lexicographically sortable key
     */
    public static String sortKey(int groupPriority, String playerName) {
        Objects.requireNonNull(playerName, "playerName");
        long weight = Integer.MAX_VALUE - (long) groupPriority;
        return String.format(Locale.ROOT, "%0" + PRIORITY_DIGITS + "d_%s", weight, playerName.toLowerCase(Locale.ROOT));
    }

    /**
     * Sorts players with the given keys, top first.
     *
     * @return a new immutable list
     */
    public static List<String> sorted(List<String> keys) {
        return keys.stream().sorted(Comparator.naturalOrder()).toList();
    }
}
