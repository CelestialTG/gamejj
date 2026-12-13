package com.customtab.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import org.yaml.snakeyaml.Yaml;

/**
 * Reads one YAML file into a string-keyed map.
 *
 * <p>Used by both the root configuration and the split files under {@code tab/}, so every
 * configuration file follows the same rules: a mapping at the root, clear errors with the file
 * name, no partial results.
 */
public final class YamlFile {

    private YamlFile() {
    }

    /**
     * @return the parsed mapping, never null (an empty file yields an empty map)
     * @throws ConfigException when the file cannot be read or its root is not a mapping
     */
    public static Map<String, Object> read(Path file) {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Object data = new Yaml().load(reader);
            if (data == null) {
                return Map.of();
            }
            if (!(data instanceof Map<?, ?> map)) {
                throw new ConfigException(file.getFileName() + " must contain a mapping at the root");
            }
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() == null) {
                    continue;
                }
                result.put(entry.getKey().toString(), entry.getValue());
            }
            return result;
        } catch (IOException e) {
            throw new ConfigException("could not read " + file.getFileName() + ": " + e.getMessage(), e);
        } catch (ConfigException e) {
            throw e;
        } catch (RuntimeException e) {
            // Malformed YAML surfaces as a parser-specific RuntimeException
            throw new ConfigException("YAML error in " + file.getFileName() + ": " + e.getMessage(), e);
        }
    }
}
