package ro.unitbv.loom;

/**
 * Rezultatul unei rulări măsurate.
 *
 * @param status        {@code OK}, {@code OOM} (OutOfMemoryError) sau {@code ERROR}
 * @param seconds       timpul de la prima trimitere până la finalizarea ultimei sarcini
 * @param throughput    sarcini finalizate pe secundă
 * @param peakHeapMb    vârful heap-ului utilizat (MB), eșantionat
 * @param peakRssMb     vârful RSS al procesului (MB), eșantionat; -1 dacă nu poate fi citit
 * @param peakThreads   vârful numărului de fire de platformă din JVM
 * @param peakConcurrent vârful numărului de sarcini simultane
 * @param completed     sarcini finalizate
 * @param error         mesajul erorii, dacă există
 */
public record RunResult(
        ExecutorKind executor,
        Scenario scenario,
        int tasks,
        int run,
        String status,
        double seconds,
        double throughput,
        double peakHeapMb,
        double peakRssMb,
        int peakThreads,
        int peakConcurrent,
        int completed,
        String error) {

    public static final String OK = "OK";
    public static final String OOM = "OOM";
    public static final String ERROR = "ERROR";

    public boolean isOk() {
        return OK.equals(status);
    }
}
