package ro.unitbv.loom.task;

import java.util.concurrent.Callable;
import ro.unitbv.loom.metrics.ConcurrencyProbe;

/** Sarcină CPU-bound: numără numerele prime până la o limită, prin împărțiri succesive. */
public final class CpuBoundTask implements Callable<Integer> {

    private final int limit;
    private final ConcurrencyProbe probe;

    public CpuBoundTask(int limit, ConcurrencyProbe probe) {
        this.limit = limit;
        this.probe = probe;
    }

    /** Numărul de numere prime din intervalul [2, limit]. */
    public static int countPrimes(int limit) {
        int count = 0;
        for (int n = 2; n <= limit; n++) {
            if (isPrime(n)) {
                count++;
            }
        }
        return count;
    }

    private static boolean isPrime(int n) {
        for (long d = 2; d * d <= n; d++) {
            if (n % d == 0) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Integer call() {
        probe.enter();
        try {
            return countPrimes(limit);
        } finally {
            probe.exit();
        }
    }
}
