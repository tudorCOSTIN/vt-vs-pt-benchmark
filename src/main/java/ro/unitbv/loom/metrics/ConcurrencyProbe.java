package ro.unitbv.loom.metrics;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Numără sarcinile aflate simultan în execuție. VisualVM și JConsole nu afișează
 * individual firele virtuale, deci concurența reală se măsoară din aplicație.
 */
public final class ConcurrencyProbe {

    private final AtomicInteger current = new AtomicInteger();
    private final AtomicInteger peak = new AtomicInteger();
    private final AtomicInteger completed = new AtomicInteger();

    public void enter() {
        int now = current.incrementAndGet();
        peak.accumulateAndGet(now, Math::max);
    }

    public void exit() {
        current.decrementAndGet();
        completed.incrementAndGet();
    }

    public int peak() {
        return peak.get();
    }

    public int completed() {
        return completed.get();
    }
}
