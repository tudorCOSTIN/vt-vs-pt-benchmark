#!/usr/bin/env bash
# Rulează toate scenariile din lucrare. Fiecare combinație (executor, scenariu, N) pornește
# un JVM nou, ca starea heap-ului și a JIT-ului unei rulări să nu influențeze următoarea.
#
# Variabile de mediu (cu valorile implicite):
#   RUNS=5        rulări măsurate per combinație (în lucrare se recomandă 10)
#   WARMUP=1      rulări de încălzire per combinație
#   TASKS="1000 10000 50000"
#   PIN_TASKS=1000
#   OUT=results/results.csv
#   JVM_OPTS="-Xms512m -Xmx2g -XX:+UseG1GC"
set -euo pipefail
cd "$(dirname "$0")/.."

JAR=target/vt-benchmark.jar
RUNS=${RUNS:-5}
WARMUP=${WARMUP:-1}
TASKS=${TASKS:-"1000 10000 50000"}
PIN_TASKS=${PIN_TASKS:-1000}
OUT=${OUT:-results/results.csv}
JVM_OPTS=${JVM_OPTS:-"-Xms512m -Xmx2g -XX:+UseG1GC"}

[ -f "$JAR" ] || { echo "Lipsește $JAR. Rulați mai întâi: mvn package" >&2; exit 1; }
mkdir -p "$(dirname "$OUT")"
rm -f "$OUT"
java -jar "$JAR" env | tee "$(dirname "$OUT")/environment.txt"
echo "RUNS=$RUNS WARMUP=$WARMUP TASKS=$TASKS PIN_TASKS=$PIN_TASKS JVM_OPTS=$JVM_OPTS" >> "$(dirname "$OUT")/environment.txt"

run() { # executor scenario tasks
  # shellcheck disable=SC2086
  java $JVM_OPTS -jar "$JAR" run --executor "$1" --scenario "$2" --tasks "$3" \
    --runs "$RUNS" --warmup "$WARMUP" --output "$OUT" || echo "!! combinația $1/$2/N=$3 s-a terminat cu eroare" >&2
}

for scenario in io cpu; do
  for n in $TASKS; do
    for executor in fixed cached virtual; do
      run "$executor" "$scenario" "$n"
    done
  done
done

# Pinning: sleep în synchronized vs. sub ReentrantLock, doar cu Virtual Threads.
for scenario in pin-sync pin-lock; do
  run virtual "$scenario" "$PIN_TASKS"
done

echo
java -jar "$JAR" summarize --input "$OUT" | tee "$(dirname "$OUT")/summary.md"
