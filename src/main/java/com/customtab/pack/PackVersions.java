package com.customtab.pack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.logging.Logger;

/**
 * Owns the published pack history: which build is current, which ones are kept, and how to switch.
 *
 * <p>Why this exists instead of "latest file wins": a build can be bad (an image cut off, a font
 * that crashes the client). Rolling back must be one command and must not require rebuilding the
 * previous state from memory. Every build publishes a numbered ZIP; this class tracks the pointer
 * and prunes old files so a busy server does not fill the disk.
 *
 * <p>Threading: file IO only, called from the pack worker or the main thread for a cheap listing;
 * the pointer is a {@code volatile} field so the render path reads it without locking.
 */
public final class PackVersions {

    /** How many builds are kept by default; the current one is always kept. */
    public static final int DEFAULT_KEEP = 5;

    private final Path directory;
    private final Logger logger;
    private final int keep;

    private volatile PackVersion current;

    public PackVersions(Path directory, int keep, Logger logger) {
        this.directory = directory;
        this.keep = Math.max(2, keep);
        this.logger = logger;
        // Set before scanning: prune() reads the current version and must not see a half-built state.
        this.current = null;
        scan();
    }

    /** Rebuilds the index from disk; the newest file becomes current when none is selected. */
    private void scan() {
        List<PackVersion> found = list();
        if (found.isEmpty()) {
            current = null;
            return;
        }
        PackVersion newest = found.get(0);
        current = current == null || current.version() < newest.version() ? newest : resolve(current.version());
        if (current == null) {
            current = newest;
        }
        // Prune on startup too, not only on publish: otherwise a server that stops building packs
        // keeps every file forever, and the disk fills with versions nobody will ever roll back to.
        prune();
    }

    /** Every published build, newest first. */
    public List<PackVersion> list() {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        List<PackVersion> versions = new ArrayList<>();
        try (var files = Files.list(directory)) {
            for (Path file : (Iterable<Path>) files.sorted()::iterator) {
                if (!Files.isRegularFile(file)) {
                    continue;
                }
                OptionalLong version = PackVersion.versionOf(file.getFileName().toString());
                if (version.isEmpty()) {
                    continue;
                }
                try {
                    versions.add(new PackVersion(version.getAsLong(), file,
                            PackFilesystem.sha1(file), Files.size(file)));
                } catch (IOException e) {
                    logger.warning("Could not index pack " + file.getFileName() + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            logger.warning("Could not list pack versions in " + directory + ": " + e.getMessage());
        }
        versions.sort(Comparator.comparingLong(PackVersion::version).reversed());
        return List.copyOf(versions);
    }

    /** The build players should receive, or empty when nothing has been published. */
    public Optional<PackVersion> current() {
        return Optional.ofNullable(current);
    }

    /** Selects a published version as current. */
    public boolean select(long version) {
        PackVersion found = resolve(version);
        if (found == null) {
            return false;
        }
        current = found;
        logger.info("Current resource pack is now v" + version);
        return true;
    }

    /** Records a freshly published build and prunes the old ones. */
    public void published(PackVersion version) {
        current = version;
        prune();
    }

    private PackVersion resolve(long version) {
        return list().stream().filter(v -> v.version() == version).findFirst().orElse(null);
    }

    /** Deletes everything beyond the keep limit, never touching the current build. */
    private void prune() {
        List<PackVersion> all = list();
        if (all.size() <= keep) {
            return;
        }
        for (int i = keep; i < all.size(); i++) {
            PackVersion version = all.get(i);
            if (current != null && version.version() == current.version()) {
                continue;
            }
            try {
                Files.deleteIfExists(version.file());
                logger.info("Pruned old resource pack v" + version.version());
            } catch (IOException e) {
                logger.warning("Could not delete " + version.file() + ": " + e.getMessage());
            }
        }
    }

    /** Suggests the next build number: one above the highest published version. */
    public long nextVersion() {
        return list().stream().mapToLong(PackVersion::version).max().orElse(0L) + 1;
    }

    public Path directory() {
        return directory;
    }
}
