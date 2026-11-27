package ro.unitbv.loom.task;

import java.time.Duration;
import java.util.concurrent.Callable;
import ro.unitbv.loom.metrics.ConcurrencyProbe;

/**
 * Demonstrează pinning-ul din Java 21: blocarea (sleep) în interiorul unui bloc
 * {@code synchronized} fixează firul virtual pe carrier. Fiecare sarcină are monitorul
 * ei (fără contenție), deci singura cauză a încetinirii este pinning-ul.
 */
public final class PinnedSyncTask implements Callable<Integer> {

    // Câmp, nu variabilă locală: monitorul scapă din metodă și JIT nu poate elimina lock-ul.
    private final Object monitor = new Object();
    private final Duration latency;
    private final ConcurrencyProbe probe;

    public PinnedSyncTask(Duration latency, ConcurrencyProbe probe) {
        this.latency = latency;
        this.probe = probe;
    }

    @Override
    public Integer call() throws InterruptedException {
        probe.enter();
        try {
            synchronized (monitor) {
                Thread.sleep(latency);
            }
            return 1;
        } finally {
            probe.exit();
        }
    }
}
