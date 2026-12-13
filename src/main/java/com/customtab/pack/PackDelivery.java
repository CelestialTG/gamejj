package com.customtab.pack;

import java.lang.reflect.Method;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

import org.bukkit.entity.Player;

import com.customtab.hosting.PackUrl;

/**
 * Hands the built pack to players and remembers who accepted it.
 *
 * <p>Uses the standard server-side resource pack mechanism, not a client modification. Both the
 * "send" call and the status event differ between Paper versions, so both are resolved once by
 * reflection: a mismatch degrades to "pack not delivered" with a clear log line instead of failing
 * the build or breaking unrelated modules.
 *
 * <p>Threading: sends happen on the main thread; accepted/declined state lives in a concurrent map
 * so the render path can read it without locking.
 */
public final class PackDelivery {

    private final ConcurrentHashMap<UUID, Status> status = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, UUID> pending = new ConcurrentHashMap<>();
    private final Logger logger;
    private final Method sendMethod;
    private final boolean sendAvailable;

    /** Player-side state of the pack. */
    public enum Status {
        NOT_SENT,
        SENT,
        ACCEPTED,
        DECLINED,
        FAILED
    }

    public PackDelivery(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
        Method resolved = null;
        for (String candidate : new String[]{"setResourcePack", "addResourcePack"}) {
            try {
                for (Method method : Player.class.getMethods()) {
                    if (!method.getName().equals(candidate)) {
                        continue;
                    }
                    Class<?>[] parameters = method.getParameterTypes();
                    boolean simple = parameters.length >= 2
                            && parameters[0] == UUID.class
                            && parameters[1] == String.class;
                    if (simple) {
                        resolved = method;
                        break;
                    }
                }
            } catch (RuntimeException ignored) {
                // keep looking
            }
            if (resolved != null) {
                break;
            }
        }
        this.sendMethod = resolved;
        this.sendAvailable = resolved != null;
        if (!sendAvailable) {
            logger.warning("This server's API has no resource pack send method; "
                    + "images will fall back to text labels.");
        }
    }

    public boolean isSendAvailable() {
        return sendAvailable;
    }

    /**
     * Sends the pack to one player. Main thread only.
     *
     * @param required currently informational: forcing acceptance is a server policy, not an API flag
     * @param prompt   whether the client shows the confirmation prompt (when the overload supports it)
     */
    public void send(Player player, PackUrl url, String sha1, boolean required, boolean prompt) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(url, "url");
        if (!sendAvailable) {
            status.put(player.getUniqueId(), Status.FAILED);
            return;
        }
        status.put(player.getUniqueId(), Status.SENT);
        try {
            UUID packId = UUID.randomUUID();
            Object[] args = buildArguments(sendMethod, packId, url.value(), sha1, prompt);
            Object result = sendMethod.invoke(player, args);
            if (result instanceof UUID id) {
                pending.put(id, player.getUniqueId());
            } else {
                pending.put(packId, player.getUniqueId());
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            status.put(player.getUniqueId(), Status.FAILED);
            logger.warning("Could not send resource pack to " + player.getName() + ": " + e);
        }
    }

    /**
     * Builds reflection arguments positionally: the first string is the URL, the next string is the
     * hash, booleans receive the prompt flag and everything else stays null (server defaults).
     * A linear pass keeps this correct for any overload shape and avoids double assignment.
     */
    private static Object[] buildArguments(Method method, UUID packId, String url, String sha1, boolean prompt) {
        Class<?>[] types = method.getParameterTypes();
        Object[] args = new Object[types.length];
        boolean urlAssigned = false;
        boolean sha1Assigned = false;
        for (int i = 0; i < types.length; i++) {
            Class<?> type = types[i];
            if (type == UUID.class) {
                args[i] = packId;
            } else if (type == String.class) {
                if (!urlAssigned) {
                    args[i] = url;
                    urlAssigned = true;
                } else if (!sha1Assigned) {
                    args[i] = sha1;
                    sha1Assigned = true;
                } else {
                    args[i] = null; // prompt text / message: keep the server default
                }
            } else if (type == boolean.class) {
                args[i] = prompt;
            } else if (type == java.net.URI.class) {
                args[i] = java.net.URI.create(url);
            } else {
                args[i] = null;
            }
        }
        return args;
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
