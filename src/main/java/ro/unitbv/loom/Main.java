package ro.unitbv.loom;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ro.unitbv.loom.metrics.CsvResults;
import ro.unitbv.loom.metrics.Summarizer;

/**
 * Punct de intrare. Comenzi:
 *
 * <pre>
 *   run        --executor fixed|cached|virtual --scenario io|cpu|pin-sync|pin-lock
 *              --tasks 1000,10000 [--runs 10] [--warmup 1] [--latency-ms 200]
 *              [--pool-size N] [--prime-limit 50000] [--output results/results.csv]
 *   summarize  --input results/results.csv [--format markdown|latex]
 *   env
 * </pre>
 */
public final class Main {

    private Main() {}

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            usage();
            System.exit(1);
        }
        String command = args[0];
        Map<String, String> options = parseOptions(Arrays.copyOfRange(args, 1, args.length));
        switch (command) {
            case "run" -> run(options);
            case "summarize" -> summarize(options);
            case "env" -> System.out.print(Environment.describe());
            default -> {
                usage();
                System.exit(1);
            }
        }
    }

    private static void run(Map<String, String> o) throws IOException {
        ExecutorKind executor = ExecutorKind.parse(require(o, "executor"));
        Scenario scenario = Scenario.parse(require(o, "scenario"));
        List<Integer> taskCounts = parseInts(require(o, "tasks"));
        int runs = Integer.parseInt(o.getOrDefault("runs", "10"));
        int warmup = Integer.parseInt(o.getOrDefault("warmup", "1"));
        long latencyMs = Long.parseLong(o.getOrDefault("latency-ms", Long.toString(BenchmarkConfig.DEFAULT_LATENCY_MS)));
        int poolSize = o.containsKey("pool-size")
                ? Integer.parseInt(o.get("pool-size"))
                : BenchmarkConfig.defaultPoolSize(scenario);
        int primeLimit = Integer.parseInt(o.getOrDefault("prime-limit", Integer.toString(BenchmarkConfig.DEFAULT_PRIME_LIMIT)));
        Path output = Path.of(o.getOrDefault("output", "results/results.csv"));

        BenchmarkRunner runner = new BenchmarkRunner();
        for (int tasks : taskCounts) {
            BenchmarkConfig config = new BenchmarkConfig(
                    executor, scenario, tasks, poolSize, Duration.ofMillis(latencyMs), primeLimit);
            List<RunResult> results = new ArrayList<>();
            BenchmarkConfig warmupConfig = config.withTasks(scenario.warmupTasks(tasks));
            for (int w = 0; w < warmup; w++) {
                runner.run(warmupConfig, -1 - w);
            }
            for (int r = 1; r <= runs; r++) {
                RunResult result = runner.run(config, r);
                results.add(result);
                System.out.printf(Locale.ROOT, "%-8s %-8s N=%-6d run %2d/%d: %-5s %8.3f s  %10.1f op/s  heap %6.0f MB  rss %6.0f MB  threads %6d  concurrent %6d%s%n",
                        executor.label(), scenario.label(), tasks, r, runs, result.status(), result.seconds(),
                        result.throughput(), result.peakHeapMb(), result.peakRssMb(), result.peakThreads(),
                        result.peakConcurrent(), result.isOk() ? "" : "  [" + result.error() + "]");
            }
            CsvResults.append(output, results);
        }
    }

    private static void summarize(Map<String, String> o) throws IOException {
        List<RunResult> results = CsvResults.read(Path.of(require(o, "input")));
        List<Summarizer.Summary> summaries = Summarizer.summarize(results);
        String format = o.getOrDefault("format", "markdown");
        System.out.print("latex".equals(format) ? Summarizer.latex(summaries) : Summarizer.markdown(summaries));
    }

    private static Map<String, String> parseOptions(String[] args) {
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            if (!args[i].startsWith("--") || i + 1 >= args.length) {
                throw new IllegalArgumentException("Argument invalid: " + args[i]);
            }
            options.put(args[i].substring(2), args[i + 1]);
        }
        return options;
    }

    private static List<Integer> parseInts(String csv) {
        return Arrays.stream(csv.split(",")).map(String::trim).map(Integer::parseInt).toList();
    }

    private static String require(Map<String, String> options, String key) {
        String value = options.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Lipsește --" + key);
        }
        return value;
    }

    private static void usage() {
        System.err.println("""
                Utilizare:
                  run       --executor fixed|cached|virtual --scenario io|cpu|pin-sync|pin-lock --tasks 1000,10000
                            [--runs 10] [--warmup 1] [--latency-ms 200] [--pool-size N] [--prime-limit 50000]
                            [--output results/results.csv]
                  summarize --input results/results.csv [--format markdown|latex]
                  env""");
    }
}
