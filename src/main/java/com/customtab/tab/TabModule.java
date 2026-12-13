package com.customtab.tab;

import java.util.Objects;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import com.customtab.core.AbstractModule;
import com.customtab.core.ModuleHealth;

/**
 * Stage 1 module: the TAB engine.
 *
 * <p>This build contains the lifecycle skeleton only: a single scheduler task with a configurable
 * interval that survives reloads, and a render counter that feeds diagnostics. Header/footer
 * rendering, groups, sorting and diff-based sending arrive in stage 1 tasks 1.2-1.8.
 */
public final class TabModule extends AbstractModule {

    public static final String ID = "tab";

    private final JavaPlugin plugin;

    private BukkitTask ticker;
    private int intervalTicks;
    private long renders;

    public TabModule(JavaPlugin plugin, int initialIntervalTicks) {
        super(ID, "TAB Engine", Objects.requireNonNull(plugin, "plugin").getLogger());
        this.plugin = plugin;
        this.intervalTicks = Math.max(1, initialIntervalTicks);
    }

    @Override
    protected void onEnable() {
        ticker = plugin.getServer().getScheduler()
                .runTaskTimer(plugin, this::tick, intervalTicks, intervalTicks);
    }

    @Override
    protected void onDisable() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
    }

    @Override
    protected ModuleHealth describeRunning() {
        return ModuleHealth.running("interval=" + intervalTicks + "t, renders=" + renders);
    }

    /** Called by the plugin after a configuration reload. Safe to call before enable. */
    public void applyInterval(int newIntervalTicks) {
        int sanitized = Math.max(1, newIntervalTicks);
        if (sanitized == intervalTicks) {
            return;
        }
        intervalTicks = sanitized;
        if (ticker != null) {
            ticker.cancel();
            ticker = plugin.getServer().getScheduler()
                    .runTaskTimer(plugin, this::tick, intervalTicks, intervalTicks);
        }
        logger().info("TAB update interval changed to " + intervalTicks + " ticks");
    }

    private void tick() {
        renders++;
        // Stage 1: header/footer rendering and diff-based sending are implemented here.
    }

    public int intervalTicks() {
        return intervalTicks;
    }

    public long renders() {
        return renders;
    }
}
