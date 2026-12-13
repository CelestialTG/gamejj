package com.customtab.tab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class GroupRegistryTest {

    private static final Group OWNER = new Group("owner", 100, "rank.owner", "[OWNER] ", "");
    private static final Group ADMIN = new Group("admin", 90, "rank.admin", "[ADMIN] ", "");
    private static final Group PLAYER = new Group("player", 10, null, "[PLAYER] ", "");

    @Test
    void highestPriorityWins() {
        GroupRegistry registry = new GroupRegistry(List.of(PLAYER, ADMIN, OWNER));

        Group result = registry.resolve(Set.of("rank.owner", "rank.admin")::contains);

        assertSame(OWNER, result);
    }

    @Test
    void defaultGroupWhenNothingMatches() {
        GroupRegistry registry = new GroupRegistry(List.of(OWNER, ADMIN, PLAYER));

        assertEquals(PLAYER, registry.resolve(permission -> false));
    }

    @Test
    void ungroupedWhenNoDefault() {
        GroupRegistry registry = new GroupRegistry(List.of(OWNER, ADMIN));

        assertEquals(GroupRegistry.UNGROUPED, registry.resolve(permission -> false));
    }

    @Test
    void permissionGroupsBeatDefaultEvenWithLowerPriority() {
        Group lowPriorityVip = new Group("vip", 5, "rank.vip", "[VIP] ", "");
        GroupRegistry registry = new GroupRegistry(List.of(PLAYER, lowPriorityVip));

        assertEquals(lowPriorityVip, registry.resolve("rank.vip"::equals));
    }

    @Test
    void allGroupsAreRankedByPriority() {
        GroupRegistry registry = new GroupRegistry(List.of(PLAYER, OWNER, ADMIN));

        assertEquals(List.of(OWNER, ADMIN, PLAYER), registry.all());
    }
}
