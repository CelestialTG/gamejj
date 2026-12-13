package com.customtab.preset;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

import org.bukkit.plugin.java.JavaPlugin;

import com.customtab.config.ConfigException;
import com.customtab.config.TabConfigValidator;

/**
 * Lists and applies presets shipped inside the jar ({@code presets/<name>/...}).
 *
 * <p>Apply algorithm (all blocking IO, run on a worker):
 * <ol>
 *   <li>read every file of the preset from the jar and keep the content in memory;</li>
 *   <li>validate the combined TAB configuration ({@link TabConfigValidator#parse});</li>
 *   <li>copy the current target files into {@code presets/backup-<timestamp>/};</li>
 *   <li>write the new files.</li>
 * </ol>
 * If any step before writing fails, nothing on disk changes. This mirrors the configuration
 * contract used everywhere else in the project: validated or untouched.
 */
public final class PresetService {

    private static final List<String> BUNDLED = List.of("smp", "anarchy", "survival", "rpg", "skyblock", "minigames");

    private final JavaPlugin plugin;
    private final Path dataFolder;
    private final Logger logger;

    public PresetService(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.dataFolder = plugin.getDataFolder().toPath();
        this.logger = plugin.getLogger();
    }

    /** Bundled preset names, in a stable order. */
    public List<String> bundled() {
        return BUNDLED;
    }

    /** Reads a preset from jar resources; throws when a referenced file is missing. */
    public Preset load(String name) {
        String id = name.toLowerCase(Locale.ROOT);
        if (!BUNDLED.contains(id)) {
            throw new IllegalArgumentException("unknown preset '" + name + "'");
        }
        Map<String, String> files = new LinkedHashMap<>();
        for (String target : List.of("tab/header.yml", "tab/footer.yml", "tab/groups.yml")) {
            String resource = "presets/" + id + "/" + target;
            if (plugin.getResource(resource) == null) {
                continue;
            }
            files.put(resource, target);
        }
        if (files.isEmpty()) {
            throw new IllegalStateException("preset '" + id + "' has no files in the jar");
        }
        return new Preset(id, "Bundled " + id + " layout", files);
    }

    /**
     * Applies a preset: validate, back up, write.
     *
     * @param name       preset id
     * @param validation called with the parsed {@code tab/} content so the caller can surface errors
     */
    public PresetApplyResult apply(String name, java.util.function.Consumer<PresetApplyResult> validation) {
        Preset preset;
        try {
            preset = load(name);
        } catch (RuntimeException e) {
            return PresetApplyResult.failure(name, e.getMessage());
        }

        Map<String, String> contents = new LinkedHashMap<>();
        try {
            for (Map.Entry<String, String> entry : preset.files().entrySet()) {
                contents.put(entry.getValue(), readResource(entry.getKey()));
            }
        } catch (IOException e) {
            return PresetApplyResult.failure(preset.name(), "could not read preset: " + e.getMessage());
        }

        try {
            validate(contents);
        } catch (ConfigException | IllegalArgumentException e) {
            PresetApplyResult failure = PresetApplyResult.failure(preset.name(), e.getMessage());
            validation.accept(failure);
            return failure;
        }

        Path backup = dataFolder.resolve("presets").resolve("backup-" + Instant.now().toEpochMilli());
        List<String> applied = new ArrayList<>();
        try {
            Files.createDirectories(backup);
            for (Map.Entry<String, String> entry : contents.entrySet()) {
                Path target = dataFolder.resolve(entry.getKey());
                if (Files.exists(target)) {
                    Files.copy(target, backup.resolve(target.getFileName()));
                }
                Files.createDirectories(target.getParent());
                Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
                applied.add(entry.getKey());
            }
        } catch (IOException e) {
            logger.severe("Preset apply failed after writing some files: " + e);
            return new PresetApplyResult(preset.name(), List.copyOf(applied), backup.toString(),
                    "write failed: " + e.getMessage());
        }
        logger.info("Preset '" + preset.name() + "' applied, backup at " + backup);
        PresetApplyResult result = new PresetApplyResult(preset.name(), applied, backup.toString(), null);
        validation.accept(result);
        return result;
    }

    private String readResource(String path) throws IOException {
        try (InputStream in = plugin.getResource(path)) {
            if (in == null) {
                throw new IOException("missing resource " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Validates the preset as a full tab configuration before anything touches the disk. */
    private static void validate(Map<String, String> contents) {
        Map<String, Object> header = parseYaml(contents.get("tab/header.yml"));
        Map<String, Object> footer = parseYaml(contents.get("tab/footer.yml"));
        Map<String, Object> groups = parseYaml(contents.get("tab/groups.yml"));
        TabConfigValidator.parse(header, footer, groups);
    }

    private static Map<String, Object> parseYaml(String text) {
        if (text == null) {
            return Map.of();
        }
        try {
            Object data = new org.yaml.snakeyaml.Yaml().load(text);
            if (data == null) {
                return Map.of();
            }
            if (!(data instanceof Map<?, ?> map)) {
                throw new ConfigException("preset file must contain a mapping");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, value) -> result.put(String.valueOf(key), value));
            return result;
        } catch (ConfigException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ConfigException("preset YAML error: " + e.getMessage());
        }
    }
}
