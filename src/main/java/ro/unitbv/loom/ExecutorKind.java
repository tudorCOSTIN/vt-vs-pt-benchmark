package ro.unitbv.loom;

import java.util.Locale;

/** Tipurile de executor comparate în studiu. */
public enum ExecutorKind {
    /** {@code Executors.newFixedThreadPool(n)} - Platform Threads, număr fix. */
    FIXED,
    /** {@code Executors.newCachedThreadPool()} - Platform Threads, creștere nelimitată. */
    CACHED,
    /** {@code Executors.newVirtualThreadPerTaskExecutor()} - Virtual Threads. */
    VIRTUAL;

    public String label() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ExecutorKind parse(String text) {
        return valueOf(text.trim().toUpperCase(Locale.ROOT));
    }
}
