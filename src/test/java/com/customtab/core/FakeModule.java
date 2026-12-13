package com.customtab.core;

import java.util.List;

/** Test double: records lifecycle calls and can be told to fail on enable or disable. */
final class FakeModule implements Module {

    private final String id;
    private final List<String> calls;
    private final boolean failOnEnable;
    private final boolean failOnDisable;

    FakeModule(String id, List<String> calls, boolean failOnEnable, boolean failOnDisable) {
        this.id = id;
        this.calls = calls;
        this.failOnEnable = failOnEnable;
        this.failOnDisable = failOnDisable;
    }

    FakeModule(String id, List<String> calls) {
        this(id, calls, false, false);
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String displayName() {
        return id;
    }

    @Override
    public void enable() {
        calls.add("enable:" + id);
        if (failOnEnable) {
            throw new IllegalStateException("boom");
        }
    }

    @Override
    public void disable() {
        calls.add("disable:" + id);
        if (failOnDisable) {
            throw new IllegalStateException("boom on disable");
        }
    }

    @Override
    public ModuleHealth health() {
        return ModuleHealth.running("fake");
    }
}
