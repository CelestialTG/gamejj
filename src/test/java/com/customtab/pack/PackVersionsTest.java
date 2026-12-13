package com.customtab.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PackVersionsTest {

    private static final Logger LOG = Logger.getLogger("test");

    private static Path publish(Path dir, long version, String content) throws IOException {
        Files.createDirectories(dir);
        Path file = dir.resolve("pack-" + version + ".zip");
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    @Test
    void listsNewestFirst(@TempDir Path dir) throws IOException {
        publish(dir, 1, "a");
        publish(dir, 2, "b");
        publish(dir, 10, "c");

        PackVersions versions = new PackVersions(dir, 5, LOG);

        assertEquals(List.of(10L, 2L, 1L),
                versions.list().stream().map(PackVersion::version).toList(),
                "numeric order, not lexicographic (10 must beat 2)");
    }

    @Test
    void newestIsCurrentOnFirstScan(@TempDir Path dir) throws IOException {
        publish(dir, 1, "a");
        publish(dir, 3, "b");

        assertEquals(3, new PackVersions(dir, 5, LOG).current().orElseThrow().version());
    }

    @Test
    void versionNumbersSurviveARestart(@TempDir Path dir) throws IOException {
        publish(dir, 7, "a");

        // A fresh instance simulates a restart: the counter must not start from 1 again.
        assertEquals(8, new PackVersions(dir, 5, LOG).nextVersion());
    }

    @Test
    void nextVersionIsOneWhenNothingExists(@TempDir Path dir) {
        assertEquals(1, new PackVersions(dir.resolve("missing"), 5, LOG).nextVersion());
    }

    @Test
    void selectingAPublishedVersionChangesCurrent(@TempDir Path dir) throws IOException {
        publish(dir, 1, "a");
        publish(dir, 2, "b");
        PackVersions versions = new PackVersions(dir, 5, LOG);

        assertTrue(versions.select(1));
        assertEquals(1, versions.current().orElseThrow().version());
        assertFalse(versions.select(99), "unknown versions are rejected, not created");
    }

    @Test
    void pruneKeepsTheCurrentBuildAndTheLimit(@TempDir Path dir) throws IOException {
        for (long v = 1; v <= 6; v++) {
            publish(dir, v, "content-" + v);
        }
        PackVersions versions = new PackVersions(dir, 2, LOG);

        // Keep = 2: the two newest survive, older files are deleted.
        assertEquals(2, versions.list().size(), versions.list().toString());
        assertEquals(6, versions.current().orElseThrow().version());
    }

    @Test
    void pruneNeverDeletesTheCurrentBuild(@TempDir Path dir) throws IOException {
        // The current build is the oldest one (an operator rolled back), and a new build is published.
        for (long v = 1; v <= 3; v++) {
            publish(dir, v, "x" + v);
        }
        PackVersions versions = new PackVersions(dir, 5, LOG);
        assertTrue(versions.select(1));
        versions.published(versions.current().orElseThrow());

        assertTrue(Files.exists(dir.resolve("pack-1.zip")), "the selected build must never be pruned");
        assertEquals(1, versions.current().orElseThrow().version());
    }

    @Test
    void startupPrunesOldBuilds(@TempDir Path dir) throws IOException {
        // Without this, a server that stops building keeps every file forever.
        for (long v = 1; v <= 5; v++) {
            publish(dir, v, "y" + v);
        }

        PackVersions versions = new PackVersions(dir, 2, LOG);

        assertEquals(2, versions.list().size(), versions.list().toString());
        assertEquals(5, versions.current().orElseThrow().version());
    }

    @Test
    void foreignFilesAreIgnored(@TempDir Path dir) throws IOException {
        publish(dir, 1, "a");
        Files.writeString(dir.resolve("notes.txt"), "hello");

        assertEquals(1, new PackVersions(dir, 5, LOG).list().size());
    }

    @Test
    void versionFileNamesAreParsedStrictly() {
        assertTrue(PackVersion.versionOf("pack-12.zip").isPresent());
        assertEquals(12, PackVersion.versionOf("pack-12.zip").orElseThrow());
        assertTrue(PackVersion.versionOf("pack-x.zip").isEmpty());
        assertTrue(PackVersion.versionOf("pack-12.zip.bak").isEmpty());
        assertTrue(PackVersion.versionOf("other-1.zip").isEmpty());
    }

    @Test
    void describeIsReadable() {
        PackVersion version = new PackVersion(3, Path.of("pack-3.zip"), "abcdef1234567890", 2048);

        String line = version.describe();

        assertTrue(line.contains("v3"), line);
        assertTrue(line.contains("2048 B"), line);
        assertTrue(line.contains("abcdef12"), line);
    }
}
