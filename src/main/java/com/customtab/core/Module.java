package com.customtab.core;

/**
 * A self-contained feature of CUSTOMTAB (TAB engine, image engine, scoreboard, ...).
 *
 * <p>Contract:
 * <ul>
 *   <li>dependencies (plugin instance, config, hooks) are injected through the constructor by
 *       the plugin main class, so the registry itself stays free of Bukkit;</li>
 *   <li>{@link #enable} runs only on the main thread and must register everything it needs;</li>
 *   <li>{@link #disable} must cancel every task and release every listener it created;</li>
 *   <li>modules are independent: a failing or disabled module must not break the others;</li>
 *   <li>{@link #health} is cheap and safe to call at any time from the main thread.</li>
 * </ul>
 */
public interface Module {

    /** Stable identifier, lower-case, also used as the config toggle key (e.g. {@code tab}). */
    String id();

    /** Human-readable name for command output. */
    String displayName();

    /** Called once on plugin enable, in registry order. */
    void enable();

    /** Called once on plugin disable, in reverse registry order. */
    void disable();

    /** Current state snapshot for diagnostics. */
    ModuleHealth health();
}
