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
 */
public final class TabContext {

    private TabContext() {
    }

    public static final String PLAYER_NAME = "player_name";
    public static final String PLAYER_PING = "player_ping";
    public static final String SERVER_ONLINE = "server_online";
    public static final String PLAYER_WORLD = "player_world";
    public static final String PLAYER_HEALTH = "player_health";

    /** Snapshot of built-ins for {@code player}. Must be called on the main thread. */
    public static PlaceholderResolver forPlayer(Player player, int serverOnline) {
        Objects.requireNonNull(player, "player");
        Map<String, String> values = new HashMap<>();
        values.put(PLAYER_NAME, player.getName());
        values.put(PLAYER_PING, Integer.toString(player.getPing()));
        values.put(SERVER_ONLINE, Integer.toString(serverOnline));
        values.put(PLAYER_WORLD, player.getWorld().getName());
        values.put(PLAYER_HEALTH, Integer.toString((int) Math.ceil(player.getHealth())));
        return new PlaceholderResolver.MapResolver(values);
    }
}
