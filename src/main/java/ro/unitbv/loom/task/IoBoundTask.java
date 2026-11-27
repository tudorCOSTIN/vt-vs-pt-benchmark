package ro.unitbv.loom.task;

import java.time.Duration;
import java.util.concurrent.Callable;
import ro.unitbv.loom.metrics.ConcurrencyProbe;

/** Sarcină I/O-bound: blochează o durată fixă, ca un apel către o BD sau un API extern. */
public final class IoBoundTask implements Callable<Integer> {

    private final Duration latency;
    private final ConcurrencyProbe probe;

    public IoBoundTask(Duration latency, ConcurrencyProbe probe) {
        this.latency = latency;
        this.probe = probe;
    }

    @Override
    public Integer call() throws InterruptedException {
        probe.enter();
        try {
            Thread.sleep(latency);
            return 1;
        } finally {
            probe.exit();
        }
    }
}
