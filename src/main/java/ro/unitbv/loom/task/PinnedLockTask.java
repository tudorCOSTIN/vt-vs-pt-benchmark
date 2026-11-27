package ro.unitbv.loom.task;

import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.locks.ReentrantLock;
import ro.unitbv.loom.metrics.ConcurrencyProbe;

/**
 * Varianta de control pentru {@link PinnedSyncTask}: același sleep sub lock, dar cu
 * {@link ReentrantLock}, care permite demontarea firului virtual (fără pinning).
 */
public final class PinnedLockTask implements Callable<Integer> {

    private final ReentrantLock lock = new ReentrantLock();
    private final Duration latency;
    private final ConcurrencyProbe probe;

    public PinnedLockTask(Duration latency, ConcurrencyProbe probe) {
        this.latency = latency;
        this.probe = probe;
    }

    @Override
    public Integer call() throws InterruptedException {
        probe.enter();
        try {
            lock.lock();
            try {
                Thread.sleep(latency);
            } finally {
                lock.unlock();
            }
            return 1;
        } finally {
            probe.exit();
        }
    }
}
