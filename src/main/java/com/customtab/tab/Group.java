package com.customtab.tab;

import java.util.Objects;

/**
 * A display group: prefix/suffix templates and a sort weight.
 *
 * @param id         group id, e.g. {@code owner}
 * @param priority   higher wins when several groups match; also the primary sort weight
 * @param permission permission required to be in the group, {@code null} for the default group
 * @param prefix     MiniMessage template shown before the player name
 * @param suffix     MiniMessage template shown after the player name
 */
public record Group(String id, int priority, String permission, String prefix, String suffix) {

    public Group {
        Objects.requireNonNull(id, "id");
        prefix = prefix == null ? "" : prefix;
        suffix = suffix == null ? "" : suffix;
    }

    /** True for the fallback group that has no permission node. */
    public boolean isDefault() {
        return permission == null || permission.isBlank();
    }
}
