package ro.unitbv.loom;

import java.util.Locale;
import java.util.concurrent.Callable;
import ro.unitbv.loom.metrics.ConcurrencyProbe;
import ro.unitbv.loom.task.CpuBoundTask;
import ro.unitbv.loom.task.IoBoundTask;
import ro.unitbv.loom.task.PinnedLockTask;
import ro.unitbv.loom.task.PinnedSyncTask;

/** Scenariile de testare. */
public enum Scenario {
    /** Scenariul A: sarcini I/O-bound (Thread.sleep). */
    IO("io", 1_000),
    /** Scenariul B: sarcini CPU-bound (numere prime). */
    CPU("cpu", 1_000),
    /** Demonstrație pinning: sleep în interiorul {@code synchronized}. */
    PIN_SYNC("pin-sync", 200),
    /** Control pentru pinning: sleep sub {@code ReentrantLock}. */
    PIN_LOCK("pin-lock", 200);

    private final String label;
    private final int warmupCap;

    Scenario(String label, int warmupCap) {
        this.label = label;
        this.warmupCap = warmupCap;
    }

    public String label() {
        return label;
    }

    /** Numărul de sarcini al rulării de încălzire (nu depășește plafonul scenariului). */
    public int warmupTasks(int tasks) {
        return Math.min(tasks, warmupCap);
    }

    public Callable<Integer> newTask(BenchmarkConfig config, ConcurrencyProbe probe) {
        return switch (this) {
            case IO -> new IoBoundTask(config.latency(), probe);
            case CPU -> new CpuBoundTask(config.primeLimit(), probe);
            case PIN_SYNC -> new PinnedSyncTask(config.latency(), probe);
            case PIN_LOCK -> new PinnedLockTask(config.latency(), probe);
        };
    }

    public static Scenario parse(String text) {
        String normalized = text.trim().toLowerCase(Locale.ROOT);
        for (Scenario s : values()) {
            if (s.label.equals(normalized)) {
                return s;
            }
        }
        throw new IllegalArgumentException("Scenariu necunoscut: " + text);
    }
}
