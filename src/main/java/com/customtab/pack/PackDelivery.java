package com.customtab.pack;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Player;

import com.customtab.hosting.PackUrl;

/**
 * Hands the built pack to players and remembers who accepted it.
 *
 * <p>Uses the standard server-side resource pack mechanism (Paper's player resource pack API), not
 * a client modification. Rejected or failed packs never break rendering: the glyph renderer decides
 * per player whether images can be drawn.
 *
 * <p>Threading: sends happen on the main thread; the accepted/declined state is a concurrent map so
 * the render path can read it without locking.
 */
public final class PackDelivery {

    private final ConcurrentHashMap<UUID, Status> status = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, UUID> pending = new ConcurrentHashMap<>();

    /** Player-side state of the pack. */
    public enum Status {
        NOT_SENT,
        SENT,
        ACCEPTED,
        DECLINED,
        FAILED
    }

    /**
     * Sends the pack to one player. Main thread only.
     *
     * @param required when true the client is forced to accept (it may kick on decline)
     * @param prompt   whether the client shows the confirmation prompt
     */
    public void send(Player player, PackUrl url, String sha1, boolean required, boolean prompt) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(url, "url");
        status.put(player.getUniqueId(), Status.SENT);
        try {
            UUID packId = UUID.randomUUID();
            player.setResourcePack(packId, url.value(), sha1, prompt, null);
            pending.put(packId, player.getUniqueId());
        } catch (RuntimeException e) {
            status.put(player.getUniqueId(), Status.FAILED);
        }
    }

    /** Called from the resource pack status listener (main thread). */
    public void onStatus(UUID packId, UUID playerId, Status newStatus) {
        pending.remove(packId);
        status.put(playerId, newStatus);
    }

    public Status statusOf(UUID playerId) {
        return status.getOrDefault(playerId, Status.NOT_SENT);
    }

    public boolean accepted(UUID playerId) {
        return statusOf(playerId) == Status.ACCEPTED;
    }

    public void forget(UUID playerId) {
        status.remove(playerId);
    }
}
