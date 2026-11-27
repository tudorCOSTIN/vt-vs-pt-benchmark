package ro.unitbv.loom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ro.unitbv.loom.metrics.CsvResults;
import ro.unitbv.loom.metrics.Stats;
import ro.unitbv.loom.metrics.Summarizer;

class ResultsTest {

    private static RunResult result(ExecutorKind kind, int run, String status, double seconds, String error) {
        return new RunResult(kind, Scenario.IO, 1000, run, status, seconds, status.equals("OK") ? 1000 / seconds : 0,
                50.0, 200.0, 40, 1000, 1000, error);
    }

    @Test
    void csvRoundTripPreservesValuesIncludingQuotedErrors(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("nested/results.csv");
        RunResult failure = result(ExecutorKind.CACHED, 2, "OOM", 3.5, "unable to create native thread, \"limit\"");
        CsvResults.append(file, List.of(result(ExecutorKind.VIRTUAL, 1, "OK", 0.25, ""), failure));
        CsvResults.append(file, List.of(result(ExecutorKind.FIXED, 1, "OK", 1.0, "")));

        List<RunResult> read = CsvResults.read(file);

        assertEquals(3, read.size());
        assertEquals(1, Files.readAllLines(file).stream().filter(l -> l.startsWith("executor,")).count(), "un singur antet");
        assertEquals("unable to create native thread, \"limit\"", read.get(1).error());
        assertEquals(ExecutorKind.FIXED, read.get(2).executor());
        assertEquals(0.25, read.get(0).seconds(), 1e-9);
    }

    @Test
    void statsComputeMeanAndSampleStandardDeviation() {
        List<Double> values = List.of(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0);
        assertEquals(5.0, Stats.mean(values), 1e-9);
        assertEquals(2.13809, Stats.stdDev(values), 1e-4);
        assertEquals(0.0, Stats.stdDev(List.of(3.0)));
    }

    @Test
    void summarizerAggregatesOkRunsAndFlagsFullFailures() {
        List<RunResult> results = List.of(
                result(ExecutorKind.VIRTUAL, 1, "OK", 0.2, ""),
                result(ExecutorKind.VIRTUAL, 2, "OK", 0.4, ""),
                result(ExecutorKind.CACHED, 1, "OOM", 9.0, "x"),
                result(ExecutorKind.CACHED, 2, "OOM", 9.0, "x"));

        List<Summarizer.Summary> summaries = Summarizer.summarize(results);

        assertEquals(2, summaries.size());
        Summarizer.Summary cached = summaries.get(0); // ordinea enumului: CACHED înaintea VIRTUAL
        assertEquals(ExecutorKind.CACHED, cached.executor());
        assertEquals(0, cached.okRuns());
        Summarizer.Summary virtual = summaries.get(1);
        assertEquals(0.3, virtual.secondsMean(), 1e-9);

        String table = Summarizer.markdown(summaries);
        assertTrue(table.contains("OOM 2/2"), table);
        assertTrue(Summarizer.latex(summaries).contains("\\\\"));
    }
}
