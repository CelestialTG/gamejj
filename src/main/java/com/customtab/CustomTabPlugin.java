package com.customtab;

import java.util.Objects;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.command.CustomTabCommand;
import com.customtab.config.ConfigService;
import com.customtab.config.RootConfig;
import com.customtab.core.ModuleRegistry;
import com.customtab.tab.TabModule;

/**
 * CUSTOMTAB entry point: wires the module registry, the configuration service and the command.
 *
 * <p>Every stage of the roadmap adds its module here (see {@code docs/CUSTOMTAB-stages.md}).
 */
public final class CustomTabPlugin extends JavaPlugin {

    private ConfigService configService;
    private ModuleRegistry modules;

    @Override
    public void onEnable() {
        configService = new ConfigService(this);
        configService.loadInitial();

        modules = new ModuleRegistry(getLogger());
        modules.register(new TabModule(this, configService.current().update().intervalTicks()));

        modules.enableAll(this::isModuleEnabled);

        Objects.requireNonNull(getCommand("customtab"), "customtab command missing from plugin.yml")
                .setExecutor(new CustomTabCommand(this));
    }

    @Override
    public void onDisable() {
        if (modules != null) {
            modules.disableAll();
        }
    }

    private boolean isModuleEnabled(String moduleId) {
        return configService.current().isModuleEnabled(moduleId);
    }

    public ConfigService configService() {
        return configService;
    }

    public ModuleRegistry modules() {
        return modules;
    }

    /**
     * Applies a freshly validated configuration to running modules.
     *
     * <p>For now only the update interval of the TAB module can change at runtime; modules that
     * are switched off or on in the file require a restart, which the reload command reports.
     */
    public void applyConfig(RootConfig config) {
        modules.find("tab")
                .filter(TabModule.class::isInstance)
                .map(TabModule.class::cast)
                .ifPresent(tab -> tab.applyInterval(config.update().intervalTicks()));
        // Reloading cannot start or stop modules yet: report which toggles changed.
        for (String id : modules.ids()) {
            if (!config.isModuleEnabled(id)) {
                getLogger().info("Module '" + id + "' is disabled in config; module toggles are "
                        + "applied after a server restart in this build.");
            }
        }
    }
}
