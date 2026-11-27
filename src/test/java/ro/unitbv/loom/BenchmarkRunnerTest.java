package ro.unitbv.loom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class BenchmarkRunnerTest {

    private static BenchmarkConfig io(ExecutorKind kind, int tasks, int poolSize) {
        return new BenchmarkConfig(kind, Scenario.IO, tasks, poolSize, Duration.ofMillis(100), 1_000);
    }

    @Test
    void virtualExecutorOverlapsAllBlockingTasks() {
        RunResult result = new BenchmarkRunner().run(io(ExecutorKind.VIRTUAL, 500, 1), 1);

        assertTrue(result.isOk(), result.error());
        assertEquals(500, result.completed());
        assertEquals(500, result.peakConcurrent(), "toate sarcinile trebuie să aștepte simultan");
        // 500 sarcini x 100 ms secvențial ar fi 50 s; suprapunerea le aduce aproape de 100 ms.
        assertTrue(result.seconds() < 5.0, "durata: " + result.seconds());
    }

    @Test
    void fixedPoolIsCappedByItsSize() {
        RunResult result = new BenchmarkRunner().run(io(ExecutorKind.FIXED, 40, 10), 1);

        assertTrue(result.isOk(), result.error());
        assertTrue(result.peakConcurrent() <= 10, "concurență: " + result.peakConcurrent());
        // 40 sarcini / 10 fire = 4 loturi de 100 ms.
        assertTrue(result.seconds() >= 0.39, "durata: " + result.seconds());
    }

    @Test
    void cpuScenarioCompletesAllTasks() {
        BenchmarkConfig config = new BenchmarkConfig(ExecutorKind.VIRTUAL, Scenario.CPU, 50, 2, Duration.ZERO, 2_000);
        RunResult result = new BenchmarkRunner().run(config, 1);

        assertTrue(result.isOk(), result.error());
        assertEquals(50, result.completed());
        assertTrue(result.throughput() > 0);
    }

    @Test
    void warmupTasksAreCappedPerScenario() {
        assertEquals(1_000, Scenario.IO.warmupTasks(50_000));
        assertEquals(500, Scenario.IO.warmupTasks(500));
        assertEquals(200, Scenario.PIN_SYNC.warmupTasks(5_000));
    }
}
