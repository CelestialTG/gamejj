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

    private PlaceholderApiHook(Logger logger, boolean present, Method setPlaceholders) {
        this.logger = logger;
        this.present = present;
        this.setPlaceholders = setPlaceholders;
    }

    /** Detects PlaceholderAPI without failing when it is absent or has an unexpected API. */
    public static PlaceholderApiHook create(Logger logger) {
        Objects.requireNonNull(logger, "logger");
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return new PlaceholderApiHook(logger, false, null);
        }
        try {
            Class<?> api = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Method method = api.getMethod("setPlaceholders", Player.class, String.class);
            logger.info("PlaceholderAPI detected; %papi_placeholder% support enabled");
            return new PlaceholderApiHook(logger, true, method);
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.warning("PlaceholderAPI found but its API is not usable: " + e);
            return new PlaceholderApiHook(logger, false, null);
        }
    }

    public boolean isPresent() {
        return present;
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
        return (raw, plugin) -> {
            if (plugin == null) {
                return "%" + raw + "%";
            }
            if (PLUGIN_OWNED_PREFIXES.contains(plugin)) {
                // Owned by a built-in resolver earlier in the chain; PAPI must not shadow it.
                return "%" + raw + "%";
            }
            try {
                Object result = setPlaceholders.invoke(null, player, "%" + raw + "%");
                return result == null ? "%" + raw + "%" : result.toString();
            } catch (ReflectiveOperationException | RuntimeException e) {
                logger.fine("Placeholder %" + raw + "% failed: " + e);
                return "%" + raw + "%";
            }
        };
    }
}
