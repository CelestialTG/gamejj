package com.customtab.animation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.config.ConfigException;
import com.customtab.config.YamlFile;

/**
 * Owns the animation definitions with the same atomic-swap contract as the other config services:
 * a reload replaces the whole set or nothing, and the cache is invalidated on success only.
 */
public final class AnimationService {

    private static final String FILE = "animations/animations.yml";

    private final Path file;
    private final Logger logger;

    private volatile AnimationRenderer renderer = AnimationRenderer.empty();
    private volatile String lastError;
    private volatile String budgetLine = "0 active, 0 updates/s";

    public AnimationService(JavaPlugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        this.file = plugin.getDataFolder().toPath().resolve(FILE);
        this.logger = plugin.getLogger();
        ensureDefault(plugin);
    }

    private void ensureDefault(JavaPlugin plugin) {
        if (Files.exists(file)) {
            return;
        }
        try (InputStream in = plugin.getResource(FILE)) {
            if (in == null) {
                logger.warning("Default resource " + FILE + " is missing from the jar");
                return;
            }
            Files.createDirectories(file.getParent());
            Files.copy(in, file);
        } catch (IOException e) {
            logger.warning("Could not write " + file + ": " + e.getMessage());
        }
    }

    /** Active renderer, never null. */
    public AnimationRenderer renderer() {
        return renderer;
    }

    public String lastError() {
        return lastError;
    }

    /** Frame changes per second of the loaded set, for diagnostics. */
    public String budgetLine() {
        return budgetLine;
    }

    public Attempt loadInitial() {
        Attempt attempt = reloadAndApply();
        if (!attempt.ok()) {
            logger.severe("Animations are invalid and stay empty: " + attempt.error());
        }
        return attempt;
    }

    /** Reload with rollback: an invalid file keeps the previous definitions running. */
    public Attempt reloadAndApply() {
        try {
            Map<String, Object> raw = YamlFile.read(file);
            Map<String, AnimationDefinition> definitions = AnimationConfig.parse(raw);
            renderer = new AnimationRenderer(definitions, new AnimationCache());
            lastError = null;
            budgetLine = AnimationBudget.describe(definitions.values(), AnimationBudget.DEFAULT_WARN_PER_SECOND);
            logger.info("Animations loaded: " + definitions.size() + " (" + budgetLine + ")");
            if (AnimationBudget.perSecond(definitions.values()) > AnimationBudget.DEFAULT_WARN_PER_SECOND) {
                logger.warning("Animation traffic " + budgetLine);
                for (String offender : AnimationBudget.overBudget(definitions.values(),
                        AnimationBudget.DEFAULT_WARN_PER_SECOND)) {
                    logger.warning("  " + offender);
                }
            }
            return new Attempt(definitions.size(), null);
        } catch (ConfigException | IllegalArgumentException e) {
            lastError = e.getMessage();
            logger.warning("Animations rejected, keeping previous set: " + e.getMessage());
            return new Attempt(0, e.getMessage());
        }
    }

    /**
     * @param count number of loaded animations when {@code ok()}
     * @param error problem description otherwise
     */
    public record Attempt(int count, String error) {

        public boolean ok() {
            return error == null;
        }
    }
}
