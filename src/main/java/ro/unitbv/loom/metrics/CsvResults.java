package ro.unitbv.loom.metrics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import ro.unitbv.loom.ExecutorKind;
import ro.unitbv.loom.RunResult;
import ro.unitbv.loom.Scenario;

/** Scrie și citește rezultatele în format CSV (câte un rând pe rulare). */
public final class CsvResults {

    public static final String HEADER =
            "executor,scenario,tasks,run,status,seconds,throughput_ops,peak_heap_mb,peak_rss_mb,"
                    + "peak_platform_threads,peak_concurrent_tasks,completed,error";

    private CsvResults() {}

    public static void append(Path file, List<RunResult> results) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        boolean isNew = Files.notExists(file) || Files.size(file) == 0;
        StringBuilder out = new StringBuilder();
        if (isNew) {
            out.append(HEADER).append('\n');
        }
        for (RunResult r : results) {
            out.append(toLine(r)).append('\n');
        }
        Files.writeString(file, out, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    static String toLine(RunResult r) {
        return String.join(",",
                r.executor().label(),
                r.scenario().label(),
                Integer.toString(r.tasks()),
                Integer.toString(r.run()),
                r.status(),
                String.format(Locale.ROOT, "%.4f", r.seconds()),
                String.format(Locale.ROOT, "%.2f", r.throughput()),
                String.format(Locale.ROOT, "%.2f", r.peakHeapMb()),
                String.format(Locale.ROOT, "%.2f", r.peakRssMb()),
                Integer.toString(r.peakThreads()),
                Integer.toString(r.peakConcurrent()),
                Integer.toString(r.completed()),
                quote(r.error()));
    }

    public static List<RunResult> read(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<RunResult> results = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            if (!lines.get(i).isBlank()) {
                results.add(fromLine(lines.get(i)));
            }
        }
        return results;
    }

    static RunResult fromLine(String line) {
        List<String> f = splitCsv(line);
        return new RunResult(
                ExecutorKind.parse(f.get(0)),
                Scenario.parse(f.get(1)),
                Integer.parseInt(f.get(2)),
                Integer.parseInt(f.get(3)),
                f.get(4),
                Double.parseDouble(f.get(5)),
                Double.parseDouble(f.get(6)),
                Double.parseDouble(f.get(7)),
                Double.parseDouble(f.get(8)),
                Integer.parseInt(f.get(9)),
                Integer.parseInt(f.get(10)),
                Integer.parseInt(f.get(11)),
                f.size() > 12 ? f.get(12) : "");
    }

    static String quote(String value) {
        String clean = value == null ? "" : value.replace('\n', ' ').replace('\r', ' ');
        return '"' + clean.replace("\"", "\"\"") + '"';
    }

    static List<String> splitCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else if (c == '"') {
                    inQuotes = false;
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }
}
