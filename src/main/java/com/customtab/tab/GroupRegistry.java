package com.customtab.tab;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Resolves which display group a player belongs to.
 *
 * <p>Rules, applied in order:
 * <ol>
 *   <li>groups requiring a permission are checked from highest priority to lowest;</li>
 *   <li>the first matching group wins; ties keep configuration order;</li>
 *   <li>when nothing matches, the default group (no permission) is used;</li>
 *   <li>when there is no default group either, {@link #UNGROUPED} is returned.</li>
 * </ol>
 *
 * <p>Pure logic: the permission check is injected as a predicate, so selection is unit-tested
 * without a server.
 */
public final class GroupRegistry {

    /** Fallback used when the configuration defines neither a match nor a default group. */
    public static final Group UNGROUPED = new Group("ungrouped", Integer.MIN_VALUE, null, "", "");

    private final List<Group> groups;
    private final Group defaultGroup;

    public GroupRegistry(List<Group> groups) {
        Objects.requireNonNull(groups, "groups");
        List<Group> ranked = new ArrayList<>(groups);
        ranked.sort(Comparator.comparingInt(Group::priority).reversed());
        this.groups = List.copyOf(ranked);
        this.defaultGroup = ranked.stream()
                .filter(Group::isDefault)
                .min(Comparator.comparingInt(Group::priority))
                .orElse(null);
    }

    public static GroupRegistry of(Map<String, Group> groups) {
        return new GroupRegistry(List.copyOf(groups.values()));
    }

    /** Selects the best group for a player; {@code hasPermission} is the player's permission check. */
    public Group resolve(java.util.function.Predicate<String> hasPermission) {
        for (Group group : groups) {
            if (!group.isDefault() && hasPermission.test(group.permission())) {
                return group;
            }
        }
        return defaultGroup != null ? defaultGroup : UNGROUPED;
    }

    public Optional<Group> find(String id) {
        return groups.stream().filter(group -> group.id().equals(id)).findFirst();
    }

    public List<Group> all() {
        return groups;
    }
}
