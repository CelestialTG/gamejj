package com.customtab.tab;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.config.TabConfigService;
import com.customtab.core.AbstractModule;
import com.customtab.core.ModuleHealth;
import com.customtab.core.UpdateBus;
import com.customtab.image.GlyphRenderer;
import com.customtab.render.PlaceholderResolver;
import com.customtab.integrations.PlaceholderApiHook;

/**
 * Stage 1 module: the TAB engine.
 *
 * <p>Owns one scheduler task, the header/footer engine with change detection, the optional
 * PlaceholderAPI hook and the quit listener that drops per-player diff state. Groups and sorting
 * are wired in task 1.3-1.4; layout and packet-level features are later stages.
 */
public final class TabModule extends AbstractModule implements Listener {

    public static final String ID = "tab";

    private final JavaPlugin plugin;
    private final TabConfigService configService;
    private final com.customtab.core.UpdateBus bus;

    private final AtomicBoolean tickErrorLogged = new AtomicBoolean(false);

    private int intervalTicks;
    /** Root-config value; the TAB config service cannot know it, so the plugin passes it in. */
    private long placeholderCacheMillis;
    private final java.util.concurrent.atomic.AtomicLong tickErrors =
            new java.util.concurrent.atomic.AtomicLong();
    private HeaderFooterEngine engine;
    private PlaceholderApiHook placeholders;
    private java.util.function.Supplier<GlyphRenderer> glyphSource = GlyphRenderer::empty;
    private java.util.function.Supplier<PlaceholderResolver> animationResolver =
            () -> (raw, plugin_) -> "%" + raw + "%";

    public TabModule(JavaPlugin plugin, TabConfigService configService, UpdateBus bus,
                     int initialIntervalTicks, long initialPlaceholderCacheMillis) {
        super(ID, "TAB Engine", Objects.requireNonNull(plugin, "plugin").getLogger());
        this.plugin = plugin;
        this.configService = Objects.requireNonNull(configService, "configService");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.intervalTicks = Math.max(1, initialIntervalTicks);
        this.placeholderCacheMillis = Math.max(0, initialPlaceholderCacheMillis);
    }

    /** Animation module injects its resolver here; absent means literal placeholder text. */
    public void animationResolver(java.util.function.Supplier<PlaceholderResolver> source) {
        this.animationResolver = java.util.Objects.requireNonNull(source, "source");
        if (engine != null) {
            engine.animationResolver(source);
        }
    }

    /** Pack module injects its glyph supplier here; absent means "text fallback". */
    public void glyphSource(java.util.function.Supplier<GlyphRenderer> source) {
        this.glyphSource = java.util.Objects.requireNonNull(source, "source");
        if (engine != null) {
            engine.glyphSource(source);
        }
    }

    @Override
    protected void onEnable() {
        placeholders = PlaceholderApiHook.create(plugin.getLogger(), placeholderCacheMillis);
        engine = new HeaderFooterEngine(placeholders, plugin.getLogger());
        engine.glyphSource(glyphSource);
        engine.animationResolver(animationResolver);
        engine.apply(configService.current(), configService.layout());
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        // The plugin owns the single ticker; this module only declares its period.
        bus.register(new UpdateBus.Job(ID, intervalTicks, context -> tick()));
    }

    @Override
    protected void onDisable() {
        HandlerList.unregisterAll(this);
        bus.unregister(ID);
    }

    /**
     * Health is part of the diagnostics contract, not of the hot path: keep it cheap and never
     * resolve placeholders here (that would double the per-tick cost on busy servers).
     */
    @Override
    protected ModuleHealth describeRunning() {
        String papi = placeholders != null && placeholders.isPresent()
                ? "PAPI on" + (placeholders.cached() ? " (cached)" : "")
                : "PAPI off";
        String mode = engine == null ? "off" : engine.diffMode();
        return ModuleHealth.running("interval=" + intervalTicks + "t, " + papi + ", mode=" + mode
                + ", " + (engine == null ? "no metrics" : engine.metrics().summary())
                + (tickErrors.get() > 0 ? ", errors=" + tickErrors.get() : ""));
    }

    /** Applies a reloaded TAB configuration set; drops diff state to force one refresh. */
    public void applyConfig() {
        if (engine != null) {
            engine.apply(configService.current(), configService.layout());
        }
    }

    /**
     * Applies the reloadable PlaceholderAPI cache length.
     *
     * <p>Rebuilding the hook is cheap (one reflective lookup) and the old cache goes away with it,
     * which is exactly what an admin wants after lowering the TTL.
     */
    public void applyPlaceholderCache(long ttlMillis) {
        if (ttlMillis == placeholderCacheMillis) {
            return;
        }
        placeholderCacheMillis = Math.max(0, ttlMillis);
        placeholders = PlaceholderApiHook.create(plugin.getLogger(), placeholderCacheMillis);
        if (engine != null) {
            engine.placeholders(placeholders);
        }
        logger().info("PlaceholderAPI cache set to " + placeholderCacheMillis + " ms");
    }

    /** Called by the plugin after a root configuration reload. Safe to call before enable. */
    public void applyInterval(int newIntervalTicks) {
        int sanitized = Math.max(1, newIntervalTicks);
        if (sanitized == intervalTicks) {
            return;
        }
        intervalTicks = sanitized;
        bus.setInterval(ID, intervalTicks);
        logger().info("TAB update interval changed to " + intervalTicks + " ticks");
    }

    /**
     * A joining player gets their header immediately instead of waiting up to one interval.
     *
     * <p>Without this, the first second of a join shows an empty TAB list — the most visible moment
     * of the whole plugin. MONITOR so the player is fully added when we render for them.
     */
    @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (engine == null) {
            return;
        }
        try {
            engine.update(event.getPlayer(), plugin.getServer().getOnlinePlayers().size());
        } catch (RuntimeException e) {
            // A failed immediate update must not cancel the join; the ticker will retry.
            recordFailure("join", e);
        }
    }

    /**
     * A world change can swap the whole header and footer (per-world {@code layout.yml}), so the
     * player is re-rendered right away instead of showing the old world's text for up to a second.
     *
     * <p>The diff cache is dropped for that player only: without it the new section would compare
     * equal to the old one whenever the text happens to match, and the client would keep the old
     * packet. Only this player is touched, so a busy teleport does not re-render the server.
     */
    @EventHandler(priority = org.bukkit.event.EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (engine == null) {
            return;
        }
        try {
            engine.forget(event.getPlayer().getUniqueId());
            engine.update(event.getPlayer(), plugin.getServer().getOnlinePlayers().size());
        } catch (RuntimeException e) {
            recordFailure("world-change", e);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (engine != null) {
            engine.forget(event.getPlayer().getUniqueId());
        }
        if (placeholders != null) {
            // Otherwise every player who ever joined keeps a cache entry for the server lifetime.
            placeholders.forget(event.getPlayer().getUniqueId());
        }
    }

    private void tick() {
        if (engine == null) {
            return;
        }
        try {
            engine.tick(plugin.getServer().getOnlinePlayers(), plugin.getServer().getOnlinePlayers().size());
        } catch (RuntimeException e) {
            recordFailure("tick", e);
        }
    }

    /**
     * Counts a failed render and logs only the first one.
     *
     * <p>One broken placeholder would otherwise print a stack trace every interval and bury the
     * console; the counter stays visible in {@code /customtab status}.
     */
    private void recordFailure(String where, RuntimeException e) {
        tickErrors.incrementAndGet();
        if (tickErrorLogged.compareAndSet(false, true)) {
            plugin.getLogger().severe("TAB render failed on " + where + ", see diagnostics: " + e);
        }
    }

    public int intervalTicks() {
        return intervalTicks;
    }

    public HeaderFooterEngine engine() {
        return engine;
    }

    public PlaceholderApiHook placeholders() {
        return placeholders;
    }
}
