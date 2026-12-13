package com.customtab.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

import org.bukkit.plugin.java.JavaPlugin;
import org.yaml.snakeyaml.Yaml;

/**
 * Owns the active configuration snapshot and its atomic replacement.
 *
 * <p>Flow for every load or reload: read YAML from disk -> parse and validate into an immutable
 * {@link RootConfig} -> only if that succeeded, swap the snapshot. If anything fails, the
 * previously active snapshot keeps serving, which is the "live reload with rollback" contract.
 *
 * <p>Threading: the file is a few kilobytes, so it is read on the calling (main) thread, the same
 * way most plugins handle {@code config.yml}. Swap is atomic through {@code volatile}.
 */
public final class ConfigService {

    private final Path file;
    private final Logger logger;

    private volatile RootConfig current = RootConfig.defaults();

    public ConfigService(JavaPlugin plugin) {
        this.file = Objects.requireNonNull(plugin, "plugin").getDataFolder().toPath().resolve("config.yml");
        this.logger = plugin.getLogger();
        plugin.saveDefaultConfig();
    }

    /** The snapshot currently in use. Never null. */
    public RootConfig current() {
        return current;
    }

    /**
     * First load during {@code onEnable}. A broken file never prevents the plugin from starting:
     * defaults are used and the error is logged, so the admin can fix it and run {@code reload}.
     */
    public Attempt loadInitial() {
        Attempt attempt = read();
        if (attempt.ok()) {
            current = attempt.config();
            logger.info("Configuration loaded from " + file);
        } else {
            logger.severe("Configuration is invalid, using defaults until fixed: " + attempt.error());
        }
        return attempt;
    }

    /**
     * Reload requested by an admin. Applies the new snapshot on success; on failure the previous
     * working snapshot stays active and the error is returned for display.
     */
    public Attempt reloadAndApply() {
        Attempt attempt = read();
        if (attempt.ok()) {
            current = attempt.config();
            logger.info("Configuration reloaded");
        } else {
            logger.warning("Configuration reload rejected, keeping previous version: " + attempt.error());
        }
        return attempt;
    }

    /** Validates the file on disk without applying it. */
    public Attempt validate() {
        return read();
    }

    private Attempt read() {
        if (!Files.exists(file)) {
            return new Attempt(null, "config.yml not found at " + file);
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Object data = new Yaml().load(reader);
            Map<String, Object> raw = toStringMap(data);
            return new Attempt(ConfigValidator.parse(raw), null);
        } catch (IOException e) {
            return new Attempt(null, "could not read " + file + ": " + e.getMessage());
        } catch (ConfigException e) {
            return new Attempt(null, e.getMessage());
        } catch (RuntimeException e) {
            // Malformed YAML surfaces as a parser-specific RuntimeException
            return new Attempt(null, "YAML error: " + e.getMessage());
        }
    }

    private static Map<String, Object> toStringMap(Object data) {
        if (data == null) {
            return Map.of();
        }
        if (!(data instanceof Map<?, ?> map)) {
            throw new ConfigException("root of config.yml must be a mapping");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            result.put(entry.getKey().toString(), entry.getValue());
        }
        return result;
    }

    /**
     * Result of one read/validate cycle.
     *
     * @param config the validated snapshot when {@code ok()}, otherwise {@code null}
     * @param error  human-readable problem when not {@code ok()}, otherwise {@code null}
     */
    public record Attempt(RootConfig config, String error) {

        public boolean ok() {
            return config != null;
        }
    }
}
