package com.customtab.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.tab.Layout;
import com.customtab.tab.LayoutParser;

/**
 * Owns the {@code tab/} configuration set with the same atomic-swap contract as
 * {@link ConfigService}: all four files are read and validated into one immutable snapshot, and
 * only a fully valid set replaces the active one.
 *
 * <p>Missing files are created from the shipped defaults on first run, so a fresh install works
 * without manual setup.
 */
public final class TabConfigService {

    private static final String[] FILES = {"header.yml", "footer.yml", "groups.yml", "layout.yml"};

    private final Path directory;
    private final Logger logger;

    private volatile TabConfigValidator.TabConfig current = TabConfigValidator.TabConfig.empty();
    private volatile Layout layout = Layout.empty();

    public TabConfigService(JavaPlugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        this.directory = plugin.getDataFolder().toPath().resolve("tab");
        this.logger = plugin.getLogger();
        ensureDefaults(plugin);
    }

    private void ensureDefaults(JavaPlugin plugin) {
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            logger.warning("Could not create " + directory + ": " + e.getMessage());
            return;
        }
        for (String name : FILES) {
            Path target = directory.resolve(name);
            if (Files.exists(target)) {
                continue;
            }
            String resource = "tab/" + name;
            try (InputStream in = plugin.getResource(resource)) {
                if (in == null) {
                    logger.warning("Default resource " + resource + " is missing from the jar");
                    continue;
                }
                Files.copy(in, target);
            } catch (IOException e) {
                logger.warning("Could not write " + target + ": " + e.getMessage());
            }
        }
    }

    /** Active snapshot. Never null. */
    public TabConfigValidator.TabConfig current() {
        return current;
    }

    /** Per-world rules from {@code tab/layout.yml}. Never null. */
    public Layout layout() {
        return layout;
    }

    /** First load during {@code onEnable}; failures keep an empty-but-valid snapshot. */
    public Attempt loadInitial() {
        Attempt attempt = read();
        if (attempt.ok()) {
            applySnapshot(attempt);
            logger.info("TAB configuration loaded (" + current.groups().size() + " groups, "
                    + (layout.hasWorldRules() ? layout.worlds().size() + " world rules" : "no world rules")
                    + ")");
        } else {
            logger.severe("TAB configuration is invalid, TAB stays empty until fixed: " + attempt.error());
        }
        return attempt;
    }

    /** Swaps both halves of the snapshot; they are validated together, so they are applied together. */
    private void applySnapshot(Attempt attempt) {
        current = attempt.config();
        layout = attempt.layout();
    }

    /** Reload with rollback: a broken set never replaces the working one. */
    public Attempt reloadAndApply() {
        Attempt attempt = read();
        if (attempt.ok()) {
            applySnapshot(attempt);
            logger.info("TAB configuration reloaded");
        } else {
            logger.warning("TAB configuration reload rejected: " + attempt.error());
        }
        return attempt;
    }

    /** Validates the files on disk without applying them. */
    public Attempt validate() {
        return read();
    }

    private Attempt read() {
        try {
            Map<String, Object> header = YamlFile.read(directory.resolve("header.yml"));
            Map<String, Object> footer = YamlFile.read(directory.resolve("footer.yml"));
            Map<String, Object> groups = YamlFile.read(directory.resolve("groups.yml"));
            Map<String, Object> layoutRaw = YamlFile.read(directory.resolve("layout.yml"));
            // The four files form one snapshot: a bad layout rejects the reload exactly like a bad
            // header would, so the admin never runs half of the new configuration.
            TabConfigValidator.TabConfig config = TabConfigValidator.parse(header, footer, groups);
            return new Attempt(config, LayoutParser.parse(layoutRaw), null);
        } catch (ConfigException e) {
            return new Attempt(null, null, e.getMessage());
        }
    }

    /**
     * @param config validated snapshot when {@code ok()}, otherwise {@code null}
     * @param error  human-readable problem when not {@code ok()}, otherwise {@code null}
     */
    public record Attempt(TabConfigValidator.TabConfig config, Layout layout, String error) {

        public boolean ok() {
            return config != null && error == null;
        }
    }
}
