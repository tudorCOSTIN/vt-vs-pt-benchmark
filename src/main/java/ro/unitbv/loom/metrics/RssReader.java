package ro.unitbv.loom.metrics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalLong;

/** Citește memoria rezidentă (RSS) a procesului curent: /proc pe Linux, {@code ps} pe macOS. */
public final class RssReader {

    private static final Path PROC_STATUS = Path.of("/proc/self/status");

    private RssReader() {}

    /** RSS în KB, sau gol dacă nu poate fi citit (de exemplu când nu se mai pot crea procese). */
    public static OptionalLong currentKb() {
        try {
            if (Files.exists(PROC_STATUS)) {
                return fromProc();
            }
            return fromPs();
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            return OptionalLong.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return OptionalLong.empty();
        }
    }

    private static OptionalLong fromProc() throws IOException {
        for (String line : Files.readAllLines(PROC_STATUS)) {
            if (line.startsWith("VmRSS:")) {
                return OptionalLong.of(parseKb(line.substring("VmRSS:".length())));
            }
        }
        return OptionalLong.empty();
    }

    private static OptionalLong fromPs() throws IOException, InterruptedException {
        Process process = new ProcessBuilder("ps", "-o", "rss=", "-p", Long.toString(ProcessHandle.current().pid()))
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        process.waitFor();
        return OptionalLong.of(parseKb(output));
    }

    static long parseKb(String text) {
        return Long.parseLong(text.replaceAll("[^0-9]", ""));
    }
}
