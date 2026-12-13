package com.customtab.hosting;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;

/**
 * A validated resource pack URL that is safe to hand to the client.
 *
 * <p>Rules: absolute http/https URL, no user info, no fragment. The URL is built by the plugin from
 * configuration, never from client input, and is revalidated before every send.
 */
public record PackUrl(String value) {

    public PackUrl {
        Objects.requireNonNull(value, "value");
        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("resource pack URL is not a URI: " + value);
        }
        if (uri.getScheme() == null || !(uri.getScheme().equals("http") || uri.getScheme().equals("https"))) {
            throw new IllegalArgumentException("resource pack URL must be http(s): " + value);
        }
        if (uri.getHost() == null) {
            throw new IllegalArgumentException("resource pack URL has no host: " + value);
        }
        if (uri.getUserInfo() != null) {
            throw new IllegalArgumentException("resource pack URL must not contain credentials");
        }
        if (uri.getFragment() != null) {
            throw new IllegalArgumentException("resource pack URL must not contain a fragment");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
