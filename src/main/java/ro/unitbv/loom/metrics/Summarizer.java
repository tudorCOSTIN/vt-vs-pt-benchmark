package ro.unitbv.loom.metrics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ToDoubleFunction;
import ro.unitbv.loom.ExecutorKind;
import ro.unitbv.loom.RunResult;
import ro.unitbv.loom.Scenario;

/** Agregă rulările pe (scenariu, N, executor) și le formatează ca tabel Markdown sau LaTeX. */
public final class Summarizer {

    /** Valorile agregate ale unui grup de rulări. */
    public record Summary(
            Scenario scenario,
            int tasks,
            ExecutorKind executor,
            int okRuns,
            int totalRuns,
            String failureStatus,
            double secondsMean,
            double secondsStdDev,
            double throughputMean,
            double heapMb,
            double rssMb,
            double platformThreads,
            double concurrentTasks) {}

    private record Key(Scenario scenario, int tasks, ExecutorKind executor) {}

    private static final Comparator<Key> ORDER = Comparator
            .comparing(Key::scenario)
            .thenComparingInt(Key::tasks)
            .thenComparing(Key::executor);

    private Summarizer() {}

    public static List<Summary> summarize(List<RunResult> results) {
        Map<Key, List<RunResult>> groups = new TreeMap<>(ORDER);
        for (RunResult r : results) {
            groups.computeIfAbsent(new Key(r.scenario(), r.tasks(), r.executor()), k -> new ArrayList<>()).add(r);
        }
        List<Summary> summaries = new ArrayList<>();
        groups.forEach((key, runs) -> summaries.add(summarizeGroup(key, runs)));
        return summaries;
    }

    private static Summary summarizeGroup(Key key, List<RunResult> runs) {
        List<RunResult> ok = runs.stream().filter(RunResult::isOk).toList();
        String failure = runs.stream().filter(r -> !r.isOk()).map(RunResult::status).findFirst().orElse("");
        List<RunResult> basis = ok.isEmpty() ? runs : ok;
        List<Double> seconds = values(ok, RunResult::seconds);
        return new Summary(
                key.scenario(), key.tasks(), key.executor(), ok.size(), runs.size(), failure,
                Stats.mean(seconds), Stats.stdDev(seconds),
                Stats.mean(values(ok, RunResult::throughput)),
                Stats.mean(values(basis, RunResult::peakHeapMb)),
                Stats.mean(values(basis, RunResult::peakRssMb)),
                Stats.mean(values(basis, r -> r.peakThreads())),
                Stats.mean(values(basis, r -> r.peakConcurrent())));
    }

    private static List<Double> values(List<RunResult> runs, ToDoubleFunction<RunResult> getter) {
        return runs.stream().map(r -> getter.applyAsDouble(r)).toList();
    }

    public static String markdown(List<Summary> summaries) {
        StringBuilder out = new StringBuilder();
        out.append("| Scenariu | N | Executor | Rulări OK | Timp (s) | Throughput (op/s) | Heap vârf (MB) | RSS vârf (MB) | Fire platformă (vârf) | Sarcini simultane (vârf) |\n");
        out.append("|---|---|---|---|---|---|---|---|---|---|\n");
        for (Summary s : summaries) {
            out.append("| ").append(String.join(" | ", cells(s))).append(" |\n");
        }
        return out.toString();
    }

    public static String latex(List<Summary> summaries) {
        StringBuilder out = new StringBuilder();
        for (Summary s : summaries) {
            out.append(String.join(" & ", cells(s))).append(" \\\\\n");
        }
        return out.toString();
    }

    private static List<String> cells(Summary s) {
        boolean failed = s.okRuns() == 0;
        String time = failed ? "—" : String.format(Locale.ROOT, "%.3f ± %.3f", s.secondsMean(), s.secondsStdDev());
        String throughput = failed ? "—" : String.format(Locale.ROOT, "%,.0f", s.throughputMean());
        String ok = failed
                ? s.failureStatus() + " " + (s.totalRuns() - s.okRuns()) + "/" + s.totalRuns()
                : s.okRuns() + "/" + s.totalRuns();
        return List.of(
                s.scenario().label(),
                Integer.toString(s.tasks()),
                s.executor().label(),
                ok,
                time,
                throughput,
                String.format(Locale.ROOT, "%.0f", s.heapMb()),
                s.rssMb() < 0 ? "n/a" : String.format(Locale.ROOT, "%.0f", s.rssMb()),
                String.format(Locale.ROOT, "%.0f", s.platformThreads()),
                String.format(Locale.ROOT, "%.0f", s.concurrentTasks()));
    }
}
