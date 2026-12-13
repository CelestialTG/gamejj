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
     * Applies a preset: read, validate, back up, write.
     *
     * @param name preset id
     */
    public PresetApplyResult apply(String name) {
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
            validate(contents, preset.name());
        } catch (ConfigException | IllegalArgumentException e) {
            return PresetApplyResult.failure(preset.name(), e.getMessage());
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
        return new PresetApplyResult(preset.name(), applied, backup.toString(), null);
    }

    /**
     * Restores the files of a backup created by {@link #apply(String)}.
     *
     * <p>The backup folder holds the previous version of each touched file under its plain name;
     * restoring writes them back and then validates the result, so a corrupted backup is detected
     * before it becomes active.
     *
     * @param backupDir folder such as {@code presets/backup-1700000000000}, or a bare folder name
     */
    public PresetApplyResult restore(String backupDir) {
        Path directory = dataFolder.resolve("presets").resolve(backupDir);
        if (!Files.isDirectory(directory)) {
            return PresetApplyResult.failure(backupDir, "backup folder not found: " + directory);
        }
        Path resolvedRoot = dataFolder.toAbsolutePath().normalize();
        if (!directory.toAbsolutePath().normalize().startsWith(resolvedRoot)) {
            return PresetApplyResult.failure(backupDir, "backup folder outside the plugin directory");
        }
        try (java.util.stream.Stream<Path> files = Files.list(directory)) {
            Map<String, String> contents = new LinkedHashMap<>();
            for (Path source : (Iterable<Path>) files.sorted()::iterator) {
                String name = source.getFileName().toString();
                String target = "tab/" + name;
                contents.put(target, Files.readString(source, StandardCharsets.UTF_8));
            }
            if (contents.isEmpty()) {
                return PresetApplyResult.failure(backupDir, "backup folder is empty");
            }
            validate(contents, "restore " + backupDir);
            List<String> restored = new ArrayList<>();
            for (Map.Entry<String, String> entry : contents.entrySet()) {
                Path target = dataFolder.resolve(entry.getKey());
                Files.createDirectories(target.getParent());
                Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
                restored.add(entry.getKey());
            }
            logger.info("Restored " + restored.size() + " files from " + directory);
            return new PresetApplyResult("restore", restored, directory.toString(), null);
        } catch (IOException e) {
            return PresetApplyResult.failure(backupDir, "restore failed: " + e.getMessage());
        } catch (ConfigException | IllegalArgumentException e) {
            return PresetApplyResult.failure(backupDir, "backup is invalid: " + e.getMessage());
        }
    }

    /** Backup folders created by earlier applies, newest first. */
    public List<String> backups() {
        Path root = dataFolder.resolve("presets");
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (java.util.stream.Stream<Path> dirs = Files.list(root)) {
            return dirs.filter(Files::isDirectory)
                    .map(path -> path.getFileName().toString())
                    .sorted(java.util.Comparator.comparingLong(PresetService::backupTime).reversed())
                    .toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    /** Sort key of a backup folder; folders that do not follow the naming scheme sort last. */
    private static long backupTime(String name) {
        if (!name.startsWith("backup-")) {
            return Long.MIN_VALUE;
        }
        try {
            return Long.parseLong(name.substring("backup-".length()));
        } catch (java.lang.NumberFormatException e) {
            return Long.MIN_VALUE;
        }
    }

    private String readResource(String path) throws IOException {
        try (InputStream in = plugin.getResource(path)) {
            if (in == null) {
                throw new IOException("missing resource " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Validates the preset as a full tab configuration before anything touches the disk.
     *
     * <p>Errors are prefixed with the preset name: the files are not on disk yet, so a bare
     * {@code header.lines[2]} would not tell the operator where to look.
     */
    static void validate(Map<String, String> contents, String preset) {
        Map<String, Object> header = parseYaml(contents.get("tab/header.yml"), preset, "tab/header.yml");
        Map<String, Object> footer = parseYaml(contents.get("tab/footer.yml"), preset, "tab/footer.yml");
        Map<String, Object> groups = parseYaml(contents.get("tab/groups.yml"), preset, "tab/groups.yml");
        try {
            TabConfigValidator.parse(header, footer, groups);
        } catch (ConfigException e) {
            throw new ConfigException("preset '" + preset + "': " + e.getMessage(), e);
        }
    }

    static Map<String, Object> parseYaml(String text, String preset, String file) {
        if (text == null) {
            return Map.of();
        }
        try {
            Object data = new org.yaml.snakeyaml.Yaml().load(text);
            if (data == null) {
                return Map.of();
            }
            if (!(data instanceof Map<?, ?> map)) {
                throw new ConfigException("preset '" + preset + "' " + file + ": root must be a mapping");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, value) -> result.put(String.valueOf(key), value));
            return result;
        } catch (ConfigException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ConfigException("preset '" + preset + "' " + file + ": YAML error: "
                    + e.getMessage(), e);
        }
    }
}
