package com.customtab.tab;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import com.customtab.config.TabConfigService;
import com.customtab.core.AbstractModule;
import com.customtab.core.ModuleHealth;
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

    private final AtomicBoolean tickErrorLogged = new AtomicBoolean(false);

    private BukkitTask ticker;
    private int intervalTicks;
    private long tickErrors;
    private HeaderFooterEngine engine;
    private PlaceholderApiHook placeholders;
    private java.util.function.Supplier<GlyphRenderer> glyphSource = GlyphRenderer::empty;
    private java.util.function.Supplier<PlaceholderResolver> animationResolver =
            () -> (raw, plugin_) -> "%" + raw + "%";

    public TabModule(JavaPlugin plugin, TabConfigService configService, int initialIntervalTicks) {
        super(ID, "TAB Engine", Objects.requireNonNull(plugin, "plugin").getLogger());
        this.plugin = plugin;
        this.configService = Objects.requireNonNull(configService, "configService");
        this.intervalTicks = Math.max(1, initialIntervalTicks);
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
        placeholders = PlaceholderApiHook.create(plugin.getLogger());
        engine = new HeaderFooterEngine(placeholders, plugin.getLogger());
        engine.glyphSource(glyphSource);
        engine.animationResolver(animationResolver);
        engine.apply(configService.current());
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        ticker = plugin.getServer().getScheduler()
                .runTaskTimer(plugin, this::tick, 1L, intervalTicks);
    }

    @Override
    protected void onDisable() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        HandlerList.unregisterAll(this);
    }

    /**
     * Health is part of the diagnostics contract, not of the hot path: keep it cheap and never
     * resolve placeholders here (that would double the per-tick cost on busy servers).
     */
    @Override
    protected ModuleHealth describeRunning() {
        String papi = placeholders != null && placeholders.isPresent() ? "PAPI on" : "PAPI off";
        String mode = engine == null ? "off" : engine.diffMode();
        return ModuleHealth.running("interval=" + intervalTicks + "t, " + papi + ", mode=" + mode
                + ", sent=" + (engine == null ? 0 : engine.sent())
                + ", skipped=" + (engine == null ? 0 : engine.skipped())
                + (tickErrors > 0 ? ", errors=" + tickErrors : ""));
    }

    /** Applies a reloaded TAB configuration set; drops diff state to force one refresh. */
    public void applyConfig() {
        if (engine != null) {
            engine.apply(configService.current());
        }
    }

    /** Called by the plugin after a root configuration reload. Safe to call before enable. */
    public void applyInterval(int newIntervalTicks) {
        int sanitized = Math.max(1, newIntervalTicks);
        if (sanitized == intervalTicks) {
            return;
        }
        intervalTicks = sanitized;
        if (ticker != null) {
            ticker.cancel();
            ticker = plugin.getServer().getScheduler()
                    .runTaskTimer(plugin, this::tick, 1L, intervalTicks);
        }
        logger().info("TAB update interval changed to " + intervalTicks + " ticks");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (engine != null) {
            engine.forget(event.getPlayer().getUniqueId());
        }
    }

    private void tick() {
        if (engine == null) {
            return;
        }
        try {
            engine.tick(plugin.getServer().getOnlinePlayers(), plugin.getServer().getOnlinePlayers().size());
        } catch (RuntimeException e) {
            // Never let one bad tick spam the console every interval: log the first, keep running.
            if (tickErrorLogged.compareAndSet(false, true)) {
                plugin.getLogger().severe("TAB render failed, see diagnostics: " + e);
            }
            tickErrors++;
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
