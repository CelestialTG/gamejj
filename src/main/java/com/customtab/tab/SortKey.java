package com.customtab.tab;

import java.util.Locale;
import java.util.Objects;

/**
 * Encodes a sort position into the team-name prefix Minecraft actually sorts by.
 *
 * <p>Why a prefix and not a comparator: vanilla sorts player-list entries by team name, then by
 * profile name. The server cannot supply its own ordering without packets, so the ordering is
 * encoded as a fixed-width, lexicographically sortable string that is put in front of the name.
 *
 * <p>Anatomy: {@code <weight, 5 digits><sep><name>}, where a bigger weight means "higher in the
 * list" and therefore a smaller printed number ({@link Integer#MAX_VALUE} minus the priority).
 * The width is fixed so {@code 00009} sorts before {@code 00010}, which plain numbers would not.
 */
public final class SortKey {

    /** Digits reserved for the weight. 5 digits cover the whole int range once inverted. */
    static final int WEIGHT_DIGITS = 10;

    private SortKey() {
    }

    /**
     * @param priority group priority, higher = closer to the top
     * @param name     tie-breaker, normally the player name
     * @return a stable key that sorts top-first with plain string comparison
     */
    public static String of(int priority, String name) {
        Objects.requireNonNull(name, "name");
        long weight = Integer.MAX_VALUE - (long) priority;
        return String.format(Locale.ROOT, "%0" + WEIGHT_DIGITS + "d_%s", weight,
                name.toLowerCase(Locale.ROOT));
    }

    /** Team name for one player: the key with characters Minecraft does not allow in team names. */
    public static String teamName(int priority, String name) {
        String key = of(priority, name);
        // Team names are limited to 16 characters on older protocols and must be unique; the name
        // part is what makes them unique, the weight part is what makes them sortable.
        return key.length() <= 16 ? key : key.substring(0, 16);
    }
}
