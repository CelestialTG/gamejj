package com.customtab.render;

import java.util.Objects;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * MiniMessage entry point with the project's fixed settings.
 *
 * <p>Strict mode: unknown tags fail at parse time instead of silently rendering as text, so a typo
 * in a template is reported by validation and diagnostics rather than shipped to players. Resolved
 * values are escaped by the renderer before they reach this parser, so strictness never rejects
 * player text.
 */
public final class MiniMessages {

    private static final MiniMessage INSTANCE = MiniMessage.builder()
            .strict(true)
            .tags(TagResolver.standard())
            .build();

    private MiniMessages() {
    }

    public static MiniMessage miniMessage() {
        return INSTANCE;
    }

    /**
     * @throws RuntimeException when markup is not valid MiniMessage (strict mode)
     */
    public static Component parse(String markup) {
        return INSTANCE.deserialize(Objects.requireNonNull(markup, "markup"));
    }
}
