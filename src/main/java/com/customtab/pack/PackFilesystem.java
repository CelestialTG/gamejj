package com.customtab.pack;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * File-level plumbing for resource packs: writing entries, hashing, atomic publish.
 *
 * <p>All methods are blocking IO and must be called from a worker thread, never from the main
 * thread. Publishing follows the same rule as world folders: build into a temporary name, then
 * rename atomically, so a crash never leaves a half-written pack under a live name.
 */
public final class PackFilesystem {

    private PackFilesystem() {
    }

    /** One file to place inside the ZIP, {@code path} uses forward slashes. */
    public record Entry(String path, byte[] data) {

        public Entry {
            if (path.contains("..") || path.startsWith("/")) {
                throw new IllegalArgumentException("unsafe entry path: " + path);
            }
        }
    }

    /**
     * Writes entries into a ZIP at {@code target}, creating parent directories.
     * The file is written to {@code target.tmp} first and moved into place afterwards.
     */
    public static void writeZip(Path target, List<Entry> entries) throws IOException {
        Files.createDirectories(target.getParent());
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        try (OutputStream out = Files.newOutputStream(tmp);
             ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Entry entry : entries) {
                ZipEntry zipEntry = new ZipEntry(entry.path());
                zip.putNextEntry(zipEntry);
                zip.write(entry.data());
                zip.closeEntry();
            }
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** SHA-1 of a file, the hash Minecraft uses to verify resource packs. */
    public static String sha1(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            try (InputStream in = Files.newInputStream(file)) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 is required by the resource pack protocol", e);
        }
    }

    /** Convenience for text entries (JSON, mcmeta). */
    public static Entry json(String path, String content) {
        return new Entry(path, content.getBytes(StandardCharsets.UTF_8));
    }
}
