package com.customtab.tab;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.customtab.render.PlaceholderResolver;

/**
 * Built-in placeholder values for one player at one point in time.
 *
 * <p>Captured on the main thread before rendering, so the render pipeline itself never touches
 * Bukkit and stays testable. External placeholders (PlaceholderAPI) are handled by a separate
 * resolver appended to the chain.
 *
 * <p>Group values come from the resolved {@link Group}: {@code %group_id%}, {@code %group_prefix%},
 * {@code %group_suffix%} and {@code %group_priority%}. The prefix and suffix are markup written by
 * the admin, so they are exposed as plain text and escaped by the renderer like any other value —
 * an operator who wants a coloured prefix in a line writes it in the template with a tag of their
 * own, or uses the reserved {@code <group_prefix>} image-less path (stage 4).
 */
public final class TabContext {

    private TabContext() {
    }

    public static final String PLAYER_NAME = "player_name";
    public static final String PLAYER_PING = "player_ping";
    public static final String SERVER_ONLINE = "server_online";
    public static final String PLAYER_WORLD = "player_world";
    public static final String PLAYER_HEALTH = "player_health";
    public static final String GROUP_ID = "group_id";
    public static final String GROUP_PREFIX = "group_prefix";
    public static final String GROUP_SUFFIX = "group_suffix";
    public static final String GROUP_PRIORITY = "group_priority";

    /** Snapshot of built-ins for {@code player}. Must be called on the main thread. */
    public static PlaceholderResolver forPlayer(Player player, int serverOnline) {
        return forPlayer(player, serverOnline, GroupRegistry.UNGROUPED);
    }

    /** Snapshot of built-ins including the player's group. Must be called on the main thread. */
    public static PlaceholderResolver forPlayer(Player player, int serverOnline, Group group) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(group, "group");
        Map<String, String> values = new HashMap<>();
        values.put(PLAYER_NAME, player.getName());
        values.put(PLAYER_PING, Integer.toString(player.getPing()));
        values.put(SERVER_ONLINE, Integer.toString(serverOnline));
        values.put(PLAYER_WORLD, player.getWorld().getName());
        values.put(PLAYER_HEALTH, Integer.toString((int) Math.ceil(player.getHealth())));
        values.put(GROUP_ID, group.id());
        values.put(GROUP_PREFIX, group.prefix());
        values.put(GROUP_SUFFIX, group.suffix());
        values.put(GROUP_PRIORITY, Integer.toString(group.priority()));
        return new PlaceholderResolver.MapResolver(values);
    }
}
