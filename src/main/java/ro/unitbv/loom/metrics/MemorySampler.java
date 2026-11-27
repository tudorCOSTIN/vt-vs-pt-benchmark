package ro.unitbv.loom.metrics;

import java.time.Duration;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicLong;

/** Fir daemon care eșantionează periodic heap-ul și RSS-ul și reține valorile maxime. */
public final class MemorySampler implements AutoCloseable {

    private static final double BYTES_PER_MB = 1024.0 * 1024.0;

    private final long intervalMs;
    private final AtomicLong peakHeapBytes = new AtomicLong();
    private final AtomicLong peakRssKb = new AtomicLong(-1);
    private final Thread thread;

    public MemorySampler(Duration interval) {
        this.intervalMs = interval.toMillis();
        // Fir de platformă explicit: eșantionarea nu trebuie să depindă de planificatorul virtual.
        this.thread = Thread.ofPlatform().daemon().name("memory-sampler").unstarted(this::loop);
    }

    public MemorySampler start() {
        sampleOnce();
        thread.start();
        return this;
    }

    private void loop() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                sampleOnce();
                Thread.sleep(intervalMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void sampleOnce() {
        Runtime rt = Runtime.getRuntime();
        peakHeapBytes.accumulateAndGet(rt.totalMemory() - rt.freeMemory(), Math::max);
        OptionalLong rss = RssReader.currentKb();
        if (rss.isPresent()) {
            peakRssKb.accumulateAndGet(rss.getAsLong(), Math::max);
        }
    }

    public double peakHeapMb() {
        return peakHeapBytes.get() / BYTES_PER_MB;
    }

    /** Vârful RSS în MB, sau -1 dacă nu a putut fi citit niciodată. */
    public double peakRssMb() {
        long kb = peakRssKb.get();
        return kb < 0 ? -1 : kb / 1024.0;
    }

    @Override
    public void close() {
        thread.interrupt();
        try {
            thread.join(1_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        sampleOnce();
    }
}
