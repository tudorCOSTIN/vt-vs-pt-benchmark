package ro.unitbv.loom;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import ro.unitbv.loom.metrics.ConcurrencyProbe;
import ro.unitbv.loom.metrics.MemorySampler;

/** Execută o rulare: trimite toate sarcinile, așteaptă finalizarea și măsoară. */
public final class BenchmarkRunner {

    private static final Duration SAMPLING_INTERVAL = Duration.ofMillis(100);
    private static final long SHUTDOWN_WAIT_SECONDS = 30;

    private final ThreadMXBean threads = ManagementFactory.getThreadMXBean();

    public RunResult run(BenchmarkConfig config, int runIndex) {
        settleJvm();
        ConcurrencyProbe probe = new ConcurrencyProbe();
        threads.resetPeakThreadCount();

        String status = RunResult.OK;
        String error = "";
        double seconds;
        int peakThreads;
        MemorySampler sampler = new MemorySampler(SAMPLING_INTERVAL).start();
        ExecutorService executor = ExecutorFactory.create(config.executor(), config.fixedPoolSize());
        long start = System.nanoTime();
        try {
            List<Future<Integer>> futures = new ArrayList<>(config.tasks());
            for (int i = 0; i < config.tasks(); i++) {
                futures.add(executor.submit(config.scenario().newTask(config, probe)));
            }
            for (Future<Integer> future : futures) {
                future.get();
            }
        } catch (OutOfMemoryError e) {
            // De regulă "unable to create native thread": limita de fire a sistemului.
            status = RunResult.OOM;
            error = String.valueOf(e.getMessage());
        } catch (ExecutionException e) {
            status = RunResult.ERROR;
            error = String.valueOf(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            status = RunResult.ERROR;
            error = "interrupted";
        }
        seconds = (System.nanoTime() - start) / 1e9;
        peakThreads = threads.getPeakThreadCount();
        shutdown(executor);
        sampler.close();

        int completed = probe.completed();
        double throughput = RunResult.OK.equals(status) ? config.tasks() / seconds : 0.0;
        return new RunResult(
                config.executor(), config.scenario(), config.tasks(), runIndex, status, seconds, throughput,
                sampler.peakHeapMb(), sampler.peakRssMb(), peakThreads, probe.peak(), completed, error);
    }

    private static void shutdown(ExecutorService executor) {
        executor.shutdownNow();
        try {
            executor.awaitTermination(SHUTDOWN_WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Aduce JVM-ul într-o stare comparabilă între rulări. */
    private static void settleJvm() {
        System.gc();
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
