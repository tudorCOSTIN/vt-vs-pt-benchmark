# Virtual Threads vs. Platform Threads în Java 21

Proiect demonstrativ pentru lucrarea *Analiză comparativă de performanță și scalabilitate între firele de execuție virtuale și firele clasice de platformă în Java 21* (Medii și Instrumente de Programare, Universitatea Transilvania din Brașov).

Compară trei executori pe patru scenarii și măsoară timp total, throughput, memorie, fire active și stabilitate.

| Executor | Construcție | Tip de fir |
|---|---|---|
| `fixed` | `Executors.newFixedThreadPool(n)` | Platform |
| `cached` | `Executors.newCachedThreadPool()` | Platform |
| `virtual` | `Executors.newVirtualThreadPerTaskExecutor()` | Virtual |

| Scenariu | Sarcină | Ce demonstrează |
|---|---|---|
| `io` (A) | `Thread.sleep(200 ms)` | scalarea pe sarcini blocante |
| `cpu` (B) | numărare de numere prime ≤ 100.000 | firele virtuale nu accelerează calculul |
| `pin-sync` | `sleep` în `synchronized` | pinning-ul din Java 21 |
| `pin-lock` | `sleep` sub `ReentrantLock` | varianta de control, fără pinning |

## Cerințe

- JDK **21** (pentru Apple Silicon alegeți build-ul **aarch64**; un JDK x64 rulează prin Rosetta și dă măsurători nereprezentative)
- Maven 3.9+ (sau IntelliJ IDEA, care îl include)

## Compilare și teste

```bash
mvn verify          # compilează, rulează cele 15 teste unitare, produce target/vt-benchmark.jar
```

## Rulare

O singură configurație:

```bash
java -Xms512m -Xmx2g -jar target/vt-benchmark.jar run \
  --executor virtual --scenario io --tasks 1000,10000,50000 --runs 10 --warmup 1 \
  --output results/results.csv
```

Toate scenariile din lucrare (fiecare combinație pornește un JVM nou):

```bash
RUNS=10 scripts/run-all.sh        # RUNS=5 implicit; durează ~15 min la 5 rulări
```

Tabelele pentru lucrare, din CSV:

```bash
java -jar target/vt-benchmark.jar summarize --input results/results.csv                  # Markdown
java -jar target/vt-benchmark.jar summarize --input results/results.csv --format latex   # rânduri LaTeX
```

Figurile (necesită `matplotlib`):

```bash
python3 -m venv .venv && .venv/bin/pip install matplotlib
.venv/bin/python scripts/plot.py results/results.csv figures
```

### Figura 3 (captură VisualVM)

Rulările din `run-all.sh` durează prea puțin pentru a fi urmărite în VisualVM. Pentru captură, prelungiți latența și atașați VisualVM la procesul `vt-benchmark.jar`:

```bash
java -Xmx2g -jar target/vt-benchmark.jar run --executor cached  --scenario io --tasks 3000 --latency-ms 30000 --runs 1 --warmup 0 --output /tmp/x.csv
java -Xmx2g -jar target/vt-benchmark.jar run --executor virtual --scenario io --tasks 3000 --latency-ms 30000 --runs 1 --warmup 0 --output /tmp/x.csv
```

VisualVM nu listează firele virtuale individual; pentru ele folosiți `jcmd <pid> Thread.dump_to_file -format=json dump.json`.
Detecția pinning-ului: `java -Djdk.tracePinnedThreads=short -jar ... run --scenario pin-sync ...`.

## Structură

```text
src/main/java/ro/unitbv/loom/
├── Main.java              # CLI: run | summarize | env
├── BenchmarkRunner.java   # trimite N sarcini, așteaptă, măsoară
├── ExecutorFactory.java   # fixed / cached / virtual
├── Scenario.java, BenchmarkConfig.java, RunResult.java, Environment.java
├── task/                  # IoBoundTask, CpuBoundTask, PinnedSyncTask, PinnedLockTask
└── metrics/               # MemorySampler, RssReader, ConcurrencyProbe, CsvResults, Summarizer, Stats
scripts/run-all.sh, scripts/plot.py
results/                   # CSV, sumar, mediu, log
figures/                   # figurile lucrării (PNG)
```

## Metodologie

- Timp: de la prima trimitere până când s-a finalizat ultima sarcină (`System.nanoTime`); închiderea executorului nu intră în măsurătoare.
- Fiecare combinație (executor, scenariu, N) rulează într-un JVM nou, cu o rulare de încălzire (necontorizată, cel mult 1.000 de sarcini) și apoi `RUNS` rulări măsurate; se raportează media ± abaterea standard de eșantion.
- Heap: eșantionat la 100 ms. RSS: eșantionat la 100 ms (`ps` pe macOS, `/proc/self/status` pe Linux); este o limită inferioară a vârfului real.
- Fire de platformă: `ThreadMXBean.getPeakThreadCount()`. Sarcini simultane: contor atomic în aplicație (firele virtuale nu apar în VisualVM).
- Dacă un executor aruncă `OutOfMemoryError` la trimitere, rularea se marchează `OOM` și nu intră în mediile de timp.

## Rezultate măsurate

Mediu: MacBook cu Apple M4 (10 nuclee: 4 performanță + 6 eficiență), 16 GB, macOS 26.6.2, Eclipse Temurin 21.0.13 aarch64, `-Xms512m -Xmx2g -XX:+UseG1GC`. 5 rulări măsurate per configurație (`results/summary.md`, `results/results.csv`).

| Scenariu | N | Executor | Rulări OK | Timp (s) | Throughput (op/s) | Fire platformă (vârf) |
|---|---|---|---|---|---|---|
| io | 1.000 | fixed(200) | 5/5 | 1,029 ± 0,002 | 972 | 208 |
| io | 1.000 | cached | 5/5 | 0,241 ± 0,001 | 4.151 | 1.008 |
| io | 1.000 | virtual | 5/5 | 0,209 ± 0,002 | 4.785 | 19 |
| io | 10.000 | fixed(200) | 5/5 | 10,214 ± 0,012 | 979 | 208 |
| io | 10.000 | cached | **OOM 5/5** | — | — | 4.073 |
| io | 10.000 | virtual | 5/5 | 0,227 ± 0,008 | 44.000 | 19 |
| io | 50.000 | fixed(200) | 5/5 | 50,993 ± 0,027 | 981 | 208 |
| io | 50.000 | cached | **OOM 4/5** | — | — | 4.074 |
| io | 50.000 | virtual | 5/5 | 0,258 ± 0,015 | 194.424 | 19 |
| cpu | 50.000 | fixed(10) | 5/5 | 20,18 ± 0,15 | 2.478 | 18 |
| cpu | 50.000 | cached | 5/5 | 21,05 ± 0,18 | 2.376 | 872 |
| cpu | 50.000 | virtual | 5/5 | 21,85 ± 0,56 | 2.290 | 18 |
| pin-sync | 1.000 | virtual | 5/5 | 20,446 ± 0,074 | 49 | 19 |
| pin-lock | 1.000 | virtual | 5/5 | 0,210 ± 0,002 | 4.758 | 19 |

Tabelul complet (inclusiv heap, RSS, CPU la N = 1.000 și 10.000): [`results/summary.md`](results/summary.md).

### Observații și limite ale măsurătorilor

- **Limita de fire pe macOS.** `newCachedThreadPool` cade la ~4.070 de fire (`unable to create native thread`), nu la zeci de mii: macOS limitează numărul de fire per proces (`sysctl kern.num_taskthreads` = 4096 pe mașina de test). Pe Linux limita depinde de `ulimit -u` și `pids.max`.
- **Cached, N = 50.000: 4/5 OOM, nu 5/5.** O rulare a supraviețuit (2,93 s), pentru că firele create primele și-au terminat `sleep`-ul și au fost refolosite chiar înainte de plafon. Comportamentul din apropierea limitei este nedeterminist.
- **CPU, N = 50.000: diferențele dintre executori sunt zgomot termic.** În rularea principală, `virtual` (ultimul executat) iese cu ~8% mai lent decât `fixed`. Într-o rerulare cu ordine alternată (`results/cpu-order-check.csv`, 6 rulări per executor) diferența dispare: `virtual` 21,04 ± 1,12 s vs. `fixed` 21,45 ± 0,19 s. Pe un laptop, timpii cresc pe parcursul unei sesiuni lungi din cauza încălzirii; pentru comparații fine, alternați ordinea sau lăsați pauze între configurații.
- **Procesor hibrid.** M4 are nuclee de performanță și de eficiență; un pool de 10 fire nu înseamnă 10 unități egale.
- **Pinning.** 1.000 de sarcini × 200 ms în `synchronized` durează ~20,4 s, adică ⌈1000/10⌉ · 0,2 s: concurența a coborât la numărul de carrier threads (10). Cu `ReentrantLock`: 0,21 s.
- Rezultatele depind de mașină și de JDK; rulați `scripts/run-all.sh` pe propriul calculator și citați propriile valori.
