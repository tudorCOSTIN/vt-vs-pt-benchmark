package ro.unitbv.loom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class ExecutorFactoryTest {

    @Test
    void virtualExecutorRunsTasksOnVirtualThreads() throws Exception {
        try (ExecutorService ex = ExecutorFactory.create(ExecutorKind.VIRTUAL, 1)) {
            boolean isVirtual = ex.submit(() -> Thread.currentThread().isVirtual()).get(5, TimeUnit.SECONDS);
            assertTrue(isVirtual);
        }
    }

    @Test
    void fixedAndCachedExecutorsRunTasksOnPlatformThreads() throws Exception {
        for (ExecutorKind kind : new ExecutorKind[] {ExecutorKind.FIXED, ExecutorKind.CACHED}) {
            try (ExecutorService ex = ExecutorFactory.create(kind, 2)) {
                boolean isVirtual = ex.submit(() -> Thread.currentThread().isVirtual()).get(5, TimeUnit.SECONDS);
                assertFalse(isVirtual, kind + " trebuie să folosească fire de platformă");
            }
        }
    }

    @Test
    void fixedExecutorRejectsNonPositivePoolSize() {
        assertThrows(IllegalArgumentException.class, () -> ExecutorFactory.create(ExecutorKind.FIXED, 0));
    }

    @Test
    void executorKindParsesCaseInsensitively() {
        assertEquals(ExecutorKind.VIRTUAL, ExecutorKind.parse(" Virtual "));
        assertThrows(IllegalArgumentException.class, () -> ExecutorKind.parse("nope"));
    }
}
