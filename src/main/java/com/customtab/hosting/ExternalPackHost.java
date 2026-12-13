package com.customtab.hosting;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

import com.customtab.config.RootConfig.ResourcePack.External;

/**
 * Validation for an externally hosted pack (2.10): the operator uploads the ZIP somewhere and gives
 * the plugin a URL and a hash.
 *
 * <p>Why a background check and not a build-time fail: the server must start even when the file
 * host is temporarily unreachable, and the check itself is IO. So the URL is validated
 * syntactically at load time (cheap, offline), and reachability is checked on a worker with a
 * short timeout. The result is a status line, not an exception.
 *
 * <p>What is verified:
 * <ol>
 *   <li>the URL is http(s), has a host, and carries no credentials or fragment ({@link PackUrl});</li>
 *   <li>the hash is either {@code auto} or a 40-character SHA-1;</li>
 *   <li>a HEAD request answers 200 with a Content-Length (a 404 means the upload never happened).</li>
 * </ol>
 */
public final class ExternalPackHost {

    /** Status of the last reachability check. */
    public enum State {
        NOT_CHECKED,
        OK,
        UNREACHABLE,
        MISCONFIGURED
    }

    /**
     * @param state   result of the last check
     * @param detail  human line, never empty
     * @param bytes   content length reported by the host, or -1 when unknown
     */
    public record Check(State state, String detail, long bytes) {

        public static Check notChecked() {
            return new Check(State.NOT_CHECKED, "not checked yet", -1);
        }

        public static Check misconfigured(String why) {
            return new Check(State.MISCONFIGURED, why, -1);
        }

        public boolean ok() {
            return state == State.OK;
        }
    }

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CustomTAB-pack-check");
        thread.setDaemon(true);
        return thread;
    });
    private final Logger logger;

    private volatile Check last = Check.notChecked();

    public ExternalPackHost(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /** Syntactic validation, no IO: called on every load and reload. */
    public static Check validate(External config) {
        if (config.url().isBlank()) {
            return Check.misconfigured("resource-pack.external.url is empty");
        }
        try {
            new PackUrl(config.url());
        } catch (IllegalArgumentException e) {
            return Check.misconfigured(e.getMessage());
        }
        String sha1 = config.sha1();
        if (!sha1.equalsIgnoreCase("auto") && !sha1.matches("[0-9a-fA-F]{40}")) {
            return Check.misconfigured("resource-pack.external.sha1 must be 'auto' or a 40-character hash");
        }
        return new Check(State.NOT_CHECKED, "valid, not checked yet", -1);
    }

    public Check last() {
        return last;
    }

    /**
     * Starts a HEAD request on the worker; the future completes with the result. Called on load,
     * on reload and by {@code /customtab pack status} when the admin asks.
     */
    public CompletableFuture<Check> checkAsync(External config) {
        Check syntactic = validate(config);
        if (syntactic.state() == State.MISCONFIGURED) {
            last = syntactic;
            return CompletableFuture.completedFuture(syntactic);
        }
        return CompletableFuture.supplyAsync(() -> {
            Check result;
            try {
                HttpRequest request = HttpRequest.newBuilder(URI.create(config.url()))
                        .method("HEAD", HttpRequest.BodyPublishers.noBody())
                        .timeout(Duration.ofSeconds(8))
                        .build();
                HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
                long bytes = response.headers().firstValueAsLong("Content-Length").orElse(-1);
                result = switch (response.statusCode()) {
                    case 200 -> new Check(State.OK, "reachable" + (bytes >= 0 ? ", " + bytes + " B" : ""), bytes);
                    case 404 -> new Check(State.UNREACHABLE, "HTTP 404: the file is not at that URL", bytes);
                    default -> new Check(State.UNREACHABLE, "HTTP " + response.statusCode(), bytes);
                };
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                result = new Check(State.UNREACHABLE, "check interrupted", -1);
            } catch (Exception e) {
                result = new Check(State.UNREACHABLE, "not reachable: " + e.getClass().getSimpleName()
                        + (e.getMessage() == null ? "" : ": " + e.getMessage()), -1);
            }
            last = result;
            if (!result.ok()) {
                logger.warning("External resource pack: " + result.detail());
            }
            return result;
        }, worker);
    }

    /** Local pack size vs the size the host reports: a mismatch means a stale upload. */
    public Optional<String> staleHint(long localBytes, Check check) {
        if (!check.ok() || check.bytes() < 0) {
            return Optional.empty();
        }
        if (check.bytes() != localBytes) {
            return Optional.of("the file on the host is " + check.bytes() + " B, the local build is "
                    + localBytes + " B: upload the new ZIP");
        }
        return Optional.empty();
    }

    public void close() {
        worker.shutdownNow();
    }
}
