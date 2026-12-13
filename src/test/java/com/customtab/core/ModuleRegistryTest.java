package com.customtab.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;

class ModuleRegistryTest {

    private final Logger logger = Logger.getLogger("ModuleRegistryTest");

    @Test
    void enablesInOrderAndDisablesInReverse() {
        List<String> calls = new ArrayList<>();
        ModuleRegistry registry = new ModuleRegistry(logger);
        registry.register(new FakeModule("first", calls));
        registry.register(new FakeModule("second", calls));

        registry.enableAll(id -> true);
        registry.disableAll();

        assertEquals(List.of("enable:first", "enable:second", "disable:second", "disable:first"), calls);
    }

    @Test
    void rejectsDuplicateIds() {
        ModuleRegistry registry = new ModuleRegistry(logger);
        registry.register(new FakeModule("tab", new ArrayList<>()));

        assertThrows(IllegalArgumentException.class,
                () -> registry.register(new FakeModule("TAB", new ArrayList<>())));
    }

    @Test
    void failingModuleDoesNotBlockOthers() {
        List<String> calls = new ArrayList<>();
        ModuleRegistry registry = new ModuleRegistry(logger);
        registry.register(new FakeModule("broken", calls, true, false));
        registry.register(new FakeModule("healthy", calls));

        registry.enableAll(id -> true);

        assertEquals(List.of("enable:broken", "enable:healthy"), calls);
        assertEquals(ModuleHealth.State.FAILED, registry.healthOf("broken").state());
        assertFalse(registry.allHealthy());
        assertTrue(registry.healthOf("healthy").isHealthy());
    }

    @Test
    void disabledModuleIsNotEnabledButIsCountedAsStopped() {
        List<String> calls = new ArrayList<>();
        ModuleRegistry registry = new ModuleRegistry(logger);
        registry.register(new FakeModule("off", calls));

        registry.enableAll(id -> false);
        registry.disableAll();

        assertEquals(List.of(), calls);
        assertEquals(ModuleHealth.State.DISABLED, registry.healthOf("off").state());
        assertTrue(registry.allHealthy());
    }

    @Test
    void failedModuleStaysFailedInHealthSnapshot() {
        ModuleRegistry registry = new ModuleRegistry(logger);
        // The fake reports running() from its own health(), but the registry must keep FAILED.
        registry.register(new FakeModule("broken", new ArrayList<>(), true, false));

        registry.enableAll(id -> true);

        assertEquals(ModuleHealth.State.FAILED, registry.healthOf("broken").state());
        assertTrue(registry.healthSnapshot().get("broken").state() == ModuleHealth.State.FAILED);
    }

    @Test
    void failingDisableIsLoggedAndDoesNotThrow() {
        List<String> calls = new ArrayList<>();
        ModuleRegistry registry = new ModuleRegistry(logger);
        registry.register(new FakeModule("a", calls, false, true));

        registry.enableAll(id -> true);
        registry.disableAll();

        assertEquals(List.of("enable:a", "disable:a"), calls);
        assertEquals(ModuleHealth.State.DISABLED, registry.healthOf("a").state());
    }
}
