package com.customtab.animation;

/**
 * Supported animation kinds.
 *
 * <p>All of them are server-side: the server swaps the text or glyphs and the client simply draws
 * what it receives. No resource pack reload happens per frame, which is why frames are limited.
 */
public enum AnimationType {

    /** Many strings shown one after another, looped. */
    FRAMES,

    /** Characters revealed one by one, then repeated or held. */
    TYPEWRITER,

    /** A gradient whose colours slide along the text. */
    GRADIENT,

    /** A two-colour pulse that alternates. */
    PULSE
}
