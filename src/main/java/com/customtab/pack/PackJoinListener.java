package com.customtab.pack;

import java.util.function.Consumer;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Offers the pack on join and forgets per-player state on quit.
 *
 * <p>Timing: {@link EventPriority#MONITOR} on join runs after other plugins have finished with the
 * player, which is the safest point to hand out a resource pack; sending earlier can race with
 * login-side plugins that still rewrite the player.
 *
 * <p>Graceful degradation: the module decides whether a pack is sent at all. A player who declines
 * or never receives it keeps the text fallback in the TAB list — delivery never throws into the
 * event and never blocks a join.
 */
public final class PackJoinListener implements Listener {

    private final Consumer<Player> onJoin;
    private final Consumer<Player> onQuit;

    /**
     * @param onJoin called for each joining player
     * @param onQuit called for each leaving player, before the server drops them
     */
    public PackJoinListener(Consumer<Player> onJoin, Consumer<Player> onQuit) {
        this.onJoin = onJoin;
        this.onQuit = onQuit;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        onJoin.accept(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDisconnect(PlayerQuitEvent event) {
        onQuit.accept(event.getPlayer());
    }
}
