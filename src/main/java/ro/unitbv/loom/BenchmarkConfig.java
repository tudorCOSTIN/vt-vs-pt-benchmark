package ro.unitbv.loom;

import java.time.Duration;

/**
 * Parametrii unei rulări.
 *
 * @param executor      tipul de executor testat
 * @param scenario      scenariul (I/O, CPU, pinning)
 * @param tasks         numărul de sarcini trimise
 * @param fixedPoolSize dimensiunea pool-ului pentru {@link ExecutorKind#FIXED}
 * @param latency       durata blocării simulate (scenariile I/O și pinning)
 * @param primeLimit    limita superioară pentru numărarea numerelor prime (scenariul CPU)
 */
public record BenchmarkConfig(
        ExecutorKind executor,
        Scenario scenario,
        int tasks,
        int fixedPoolSize,
        Duration latency,
        int primeLimit) {

    public static final int DEFAULT_IO_POOL_SIZE = 200;
    public static final long DEFAULT_LATENCY_MS = 200;
    public static final int DEFAULT_PRIME_LIMIT = 100_000;

    public BenchmarkConfig {
        if (tasks < 1) {
            throw new IllegalArgumentException("tasks trebuie să fie >= 1");
        }
    }

    /** Dimensiunea implicită a pool-ului fix: 200 pentru I/O (ca Tomcat), nr. de nuclee pentru CPU. */
    public static int defaultPoolSize(Scenario scenario) {
        return scenario == Scenario.CPU ? Runtime.getRuntime().availableProcessors() : DEFAULT_IO_POOL_SIZE;
    }

    public BenchmarkConfig withTasks(int newTasks) {
        return new BenchmarkConfig(executor, scenario, newTasks, fixedPoolSize, latency, primeLimit);
    }
}
