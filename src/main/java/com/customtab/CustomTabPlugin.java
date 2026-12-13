package com.customtab;

import java.util.Objects;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.command.CustomTabCommand;
import com.customtab.config.ConfigService;
import com.customtab.config.RootConfig;
import com.customtab.config.TabConfigService;
import com.customtab.core.ModuleRegistry;
import com.customtab.core.UpdateBus;
import com.customtab.animation.AnimationModule;
import com.customtab.pack.PackModule;
import com.customtab.preset.PresetModule;
import com.customtab.tab.TabModule;

/**
 * CUSTOMTAB entry point: wires the module registry, configuration services and the command.
 *
 * <p>Every stage of the roadmap adds its module here (see {@code docs/CUSTOMTAB-stages.md}).
 */
public final class CustomTabPlugin extends JavaPlugin {

    private ConfigService configService;
    private TabConfigService tabConfigService;
    private ModuleRegistry modules;
    private UpdateBus updateBus;
    private org.bukkit.scheduler.BukkitTask ticker;

    @Override
    public void onEnable() {
        configService = new ConfigService(this);
        configService.loadInitial();

        tabConfigService = new TabConfigService(this);
        tabConfigService.loadInitial();

        // One ticker for every periodic feature: features ask the bus, the bus asks the server.
        // A failing feature is counted and reported once instead of spamming the console.
        updateBus = new UpdateBus(line -> getLogger().warning("Update job failed: " + line));

        modules = new ModuleRegistry(getLogger());
        modules.register(new TabModule(this, tabConfigService, updateBus,
                configService.current().update().intervalTicks(),
                configService.current().update().placeholderCacheMillis()));
        modules.register(new AnimationModule(this));
        modules.register(new PackModule(this, configService.current().resourcePack().assets().toBudget(), configService::current));
        modules.register(new PresetModule(this));

        modules.enableAll(this::isModuleEnabled);

        ticker = getServer().getScheduler().runTaskTimer(this, this::tickBus, 1L, 1L);

        // Pack engine feeds the TAB renderer with glyph characters; absent pack = text fallback.
        modules.find("tab").filter(TabModule.class::isInstance).map(TabModule.class::cast)
                .ifPresent(tab -> modules.find("pack")
                        .filter(PackModule.class::isInstance).map(PackModule.class::cast)
                        .ifPresent(pack -> tab.glyphSource(pack::glyphs)));

        // Animation engine resolves %anim:id%; absent module = literal placeholder text.
        modules.find("tab").filter(TabModule.class::isInstance).map(TabModule.class::cast)
                .ifPresent(tab -> modules.find("animation")
                        .filter(AnimationModule.class::isInstance).map(AnimationModule.class::cast)
                        .ifPresent(animation -> tab.animationResolver(animation::resolver)));

        Objects.requireNonNull(getCommand("customtab"), "customtab command missing from plugin.yml")
                .setExecutor(new CustomTabCommand(this));
    }

    @Override
    public void onDisable() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
        if (modules != null) {
            modules.disableAll();
        }
    }

    /** One bus tick per server tick; jobs decide whether they are due. */
    private void tickBus() {
        if (updateBus != null) {
            updateBus.tick(getServer().getOnlinePlayers().size());
        }
    }

    public UpdateBus updateBus() {
        return updateBus;
    }

    private boolean isModuleEnabled(String moduleId) {
        return configService.current().isModuleEnabled(moduleId);
    }

    public ConfigService configService() {
        return configService;
    }

    public TabConfigService tabConfigService() {
        return tabConfigService;
    }

    public ModuleRegistry modules() {
        return modules;
    }

    /**
     * Applies reloaded configuration to running modules.
     *
     * <p>Root config changes (interval) apply immediately; {@code tab/} files are re-read and swapped
     * in only after validation. Module on/off toggles require a restart in this build.
     */
    public void applyConfig(RootConfig config) {
        modules.find("tab")
                .filter(TabModule.class::isInstance)
                .map(TabModule.class::cast)
                .ifPresent(tab -> {
                    tab.applyInterval(config.update().intervalTicks());
                    tab.applyPlaceholderCache(config.update().placeholderCacheMillis());
                    tab.applyConfig();
                });
        for (String id : modules.ids()) {
            if (!config.isModuleEnabled(id)) {
                getLogger().info("Module '" + id + "' is disabled in config; module toggles are "
                        + "applied after a server restart in this build.");
            }
        }
    }
}
