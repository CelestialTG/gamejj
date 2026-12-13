package com.customtab.pack;

import java.nio.file.Path;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One published pack build.
 *
 * <p>Versions are files named {@code pack-<n>.zip} in {@code resourcepack/versions/}. The number is
 * the version: it is monotonic, it is readable by a human, and it makes rollback a file selection
 * rather than a restore from backup.
 *
 * @param version build number
 * @param file    ZIP on disk
 * @param sha1    hash of that file, computed once at publish time
 * @param bytes   size in bytes, for the "why is my pack so big" question
 */
public record PackVersion(long version, Path file, String sha1, long bytes) {

    private static final Pattern NAME = Pattern.compile("pack-(\\d+)\\.zip");

    public PackVersion {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(sha1, "sha1");
        if (version < 1) {
            throw new IllegalArgumentException("pack version must be >= 1");
        }
        if (bytes < 0) {
            throw new IllegalArgumentException("pack size must be >= 0");
        }
    }

    /** Parses {@code pack-7.zip}; empty when the name does not follow the scheme. */
    public static java.util.OptionalLong versionOf(String fileName) {
        Matcher matcher = NAME.matcher(fileName);
        if (!matcher.matches()) {
            return java.util.OptionalLong.empty();
        }
        try {
            return java.util.OptionalLong.of(Long.parseLong(matcher.group(1)));
        } catch (NumberFormatException e) {
            return java.util.OptionalLong.empty();
        }
    }

    /** Human line for {@code /customtab pack list}. */
    public String describe() {
        return "v" + version + " (" + bytes + " B, sha1 " + sha1.substring(0, Math.min(8, sha1.length()))
                + ")";
    }
}
