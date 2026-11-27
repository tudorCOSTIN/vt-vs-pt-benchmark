package ro.unitbv.loom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import ro.unitbv.loom.metrics.ConcurrencyProbe;
import ro.unitbv.loom.task.CpuBoundTask;
import ro.unitbv.loom.task.IoBoundTask;
import ro.unitbv.loom.task.PinnedLockTask;
import ro.unitbv.loom.task.PinnedSyncTask;

class TaskTest {

    @Test
    void countPrimesMatchesKnownValues() {
        assertEquals(0, CpuBoundTask.countPrimes(1));
        assertEquals(4, CpuBoundTask.countPrimes(10));
        assertEquals(25, CpuBoundTask.countPrimes(100));
        assertEquals(5133, CpuBoundTask.countPrimes(50_000));
    }

    @Test
    void ioTaskBlocksForAtLeastTheLatency() throws Exception {
        ConcurrencyProbe probe = new ConcurrencyProbe();
        long start = System.nanoTime();
        new IoBoundTask(Duration.ofMillis(50), probe).call();
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        assertTrue(elapsedMs >= 49, "durata măsurată: " + elapsedMs + " ms");
        assertEquals(1, probe.completed());
    }

    @Test
    void pinnedTasksReturnOneAndRecordCompletion() throws Exception {
        ConcurrencyProbe probe = new ConcurrencyProbe();
        assertEquals(1, new PinnedSyncTask(Duration.ofMillis(1), probe).call());
        assertEquals(1, new PinnedLockTask(Duration.ofMillis(1), probe).call());
        assertEquals(2, probe.completed());
    }

    @Test
    void probeTracksPeakConcurrency() {
        ConcurrencyProbe probe = new ConcurrencyProbe();
        probe.enter();
        probe.enter();
        probe.exit();
        probe.enter();
        assertEquals(2, probe.peak());
        assertEquals(1, probe.completed());
    }
}
