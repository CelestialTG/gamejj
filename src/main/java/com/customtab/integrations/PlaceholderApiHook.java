package com.customtab.integrations;

import java.lang.reflect.Method;
import java.util.Objects;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.customtab.render.PlaceholderResolver;

/**
 * Optional PlaceholderAPI support, wired by reflection so the build has no hard dependency and a
 * missing plugin degrades to "placeholder stays as-is".
 *
 * <p>Threading: PlaceholderAPI expansions are not guaranteed to be async-safe, so {@link #resolve}
 * must only be called from the main thread. Rendering already happens there.
 */
public final class PlaceholderApiHook {

    private final Logger logger;
    /** Prefixes resolved by built-in modules; the PAPI hook must leave them alone. */
    private static final java.util.Set<String> PLUGIN_OWNED_PREFIXES = java.util.Set.of("anim");

    private final boolean present;
    private final Method setPlaceholders;
    /** How long a resolved value is reused, in nanoseconds; 0 disables the cache. */
    private final long ttlNanos;
    /** Per-player resolved values; cleared on quit by {@link #forget(java.util.UUID)}. */
    private final java.util.Map<java.util.UUID, java.util.Map<String, Cached>> caches =
            new java.util.concurrent.ConcurrentHashMap<>();

    private PlaceholderApiHook(Logger logger, boolean present, Method setPlaceholders, long ttlMillis) {
        this.logger = logger;
        this.present = present;
        this.setPlaceholders = setPlaceholders;
        this.ttlNanos = Math.max(0, ttlMillis) * 1_000_000L;
    }

    /**
     * Detects PlaceholderAPI without failing when it is absent or has an unexpected API.
     *
     * @param ttlMillis how long one resolved placeholder value is reused (0 = every render)
     */
    public static PlaceholderApiHook create(Logger logger, long ttlMillis) {
        Objects.requireNonNull(logger, "logger");
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return new PlaceholderApiHook(logger, false, null, ttlMillis);
        }
        try {
            Class<?> api = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Method method = api.getMethod("setPlaceholders", Player.class, String.class);
            logger.info("PlaceholderAPI detected; %papi_placeholder% support enabled"
                    + (ttlMillis > 0 ? " (values cached for " + ttlMillis + " ms)" : ""));
            return new PlaceholderApiHook(logger, true, method, ttlMillis);
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.warning("PlaceholderAPI found but its API is not usable: " + e);
            return new PlaceholderApiHook(logger, false, null, ttlMillis);
        }
    }

    public boolean isPresent() {
        return present;
    }

    /** True when resolved values are reused instead of being recomputed every render. */
    public boolean cached() {
        return ttlNanos > 0;
    }

    /** Drops a player's cached values; called on quit so the map does not grow with the player base. */
    public void forget(java.util.UUID player) {
        caches.remove(player);
    }

    /** Number of players with cached values, for {@code /customtab status}. */
    public int cacheSize() {
        return caches.size();
    }

    private String callExpansion(Player player, String raw) {
        try {
            Object result = setPlaceholders.invoke(null, player, "%" + raw + "%");
            return result == null ? "%" + raw + "%" : result.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.fine("Placeholder %" + raw + "% failed: " + e);
            return "%" + raw + "%";
        }
    }

    /** One resolved value and the nanoTime it was produced at. */
    private record Cached(String value, long at) {
    }

    /**
     * Resolver for the render chain. Unknown/non-PAPI names pass through unchanged, so the built-in
     * resolver earlier in the chain keeps priority and unknown text stays visible for debugging.
     */
    public PlaceholderResolver resolverFor(Player player) {
        Objects.requireNonNull(player, "player");
        if (!present) {
            return (raw, plugin) -> "%" + raw + "%";
        }
        // One cache per player, shared by every render of that player. A cache created per render
        // would only dedupe header vs footer and never survive to the next tick, which is exactly
        // the case a TTL exists for.
        java.util.Map<String, Cached> cache = caches.computeIfAbsent(player.getUniqueId(),
                ignored -> new java.util.concurrent.ConcurrentHashMap<>());
        return (raw, plugin) -> {
            if (plugin == null) {
                return "%" + raw + "%";
            }
            if (PLUGIN_OWNED_PREFIXES.contains(plugin)) {
                // Owned by a built-in resolver earlier in the chain; PAPI must not shadow it.
                return "%" + raw + "%";
            }
            long now = System.nanoTime();
            if (ttlNanos > 0) {
                Cached hit = cache.get(raw);
                if (hit != null && now - hit.at() < ttlNanos) {
                    return hit.value();
                }
            }
            String value = callExpansion(player, raw);
            if (ttlNanos > 0) {
                cache.put(raw, new Cached(value, now));
            }
            return value;
        };
    }
}
