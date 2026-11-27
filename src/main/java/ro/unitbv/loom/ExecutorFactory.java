package ro.unitbv.loom;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Construiește {@link ExecutorService}-ul corespunzător fiecărui {@link ExecutorKind}. */
public final class ExecutorFactory {

    private ExecutorFactory() {}

    public static ExecutorService create(ExecutorKind kind, int fixedPoolSize) {
        return switch (kind) {
            case FIXED -> {
                if (fixedPoolSize < 1) {
                    throw new IllegalArgumentException("fixedPoolSize trebuie să fie >= 1: " + fixedPoolSize);
                }
                yield Executors.newFixedThreadPool(fixedPoolSize);
            }
            case CACHED -> Executors.newCachedThreadPool();
            case VIRTUAL -> Executors.newVirtualThreadPerTaskExecutor();
        };
    }
}
