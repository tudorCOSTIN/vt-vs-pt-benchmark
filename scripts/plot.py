#!/usr/bin/env python3
"""Generează figurile lucrării din results/results.csv (necesită matplotlib).

    python3 -m venv .venv && .venv/bin/pip install matplotlib
    .venv/bin/python scripts/plot.py [results/results.csv] [figures/]
"""
import csv
import statistics
import sys
from collections import defaultdict
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402

COLORS = {"fixed": "#c0392b", "cached": "#e67e22", "virtual": "#1f6f8b"}
LABELS = {"fixed": "Fixed pool (Platform)", "cached": "Cached pool (Platform)", "virtual": "Virtual Threads"}
EXECUTORS = ["fixed", "cached", "virtual"]

matplotlib.rcParams["pdf.fonttype"] = 42  # fonturi încorporate, acceptate de Overleaf


def save(fig, out):
    """Scrie figura ca PNG (previzualizare) și PDF (vectorial, pentru LaTeX)."""
    fig.savefig(out, dpi=200)
    fig.savefig(Path(out).with_suffix(".pdf"))


def load(path):
    groups = defaultdict(list)
    for row in csv.DictReader(open(path, encoding="utf-8")):
        groups[(row["scenario"], row["executor"], int(row["tasks"]))].append(row)
    return groups


def stat(rows, column):
    values = [float(r[column]) for r in rows if r["status"] == "OK"]
    if not values:
        return None, None
    return statistics.mean(values), (statistics.stdev(values) if len(values) > 1 else 0.0)


def sizes(groups, scenario):
    return sorted({n for (s, _, n) in groups if s == scenario})


def fig_io_time(groups, out):
    ns = sizes(groups, "io")
    fig, ax = plt.subplots(figsize=(7, 4.2))
    fail_y = 0.12  # banda de eșec, sub latența unei sarcini
    for ex in EXECUTORS:
        xs, ys, es = [], [], []
        for n in ns:
            rows = groups.get(("io", ex, n), [])
            failed = [r for r in rows if r["status"] != "OK"]
            if failed:
                # Un punct cu rulări eșuate nu se desenează ca timp: se marchează cu X și numărul de eșecuri.
                ax.scatter([n], [fail_y], marker="X", s=120, color=COLORS[ex], zorder=5)
                ax.annotate(f"OutOfMemoryError\n({len(failed)}/{len(rows)} rulări)", (n, fail_y),
                            textcoords="offset points", xytext=(0, -28), ha="center", fontsize=8, color=COLORS[ex])
                continue
            mean, sd = stat(rows, "seconds")
            if mean is not None:
                xs.append(n), ys.append(mean), es.append(sd)
        ax.errorbar(xs, ys, yerr=es, marker="o", color=COLORS[ex], label=LABELS[ex], capsize=3)
    ax.axhline(0.2, ls=":", color="gray")
    ax.text(ns[-1], 0.19, "latența unei sarcini (200 ms)", fontsize=8, color="gray", va="top", ha="right")
    ax.set_ylim(0.04, 80)
    ax.set_xlim(ns[0] * 0.7, ns[-1] * 1.9)
    ax.set_xscale("log"), ax.set_yscale("log")
    ax.set_xticks(ns), ax.set_xticklabels([f"{n:,}".replace(",", ".") for n in ns])
    ax.set_xlabel("Număr de sarcini concurente"), ax.set_ylabel("Timp total (s)")
    ax.legend(), ax.grid(True, which="both", alpha=0.25)
    fig.tight_layout(), save(fig, out), plt.close(fig)


def fig_io_resources(groups, out):
    ns = sizes(groups, "io")
    fig, (a1, a2) = plt.subplots(1, 2, figsize=(10, 4))
    width = 0.27
    for i, ex in enumerate(EXECUTORS):
        for ax, column, ylabel in ((a1, "peak_platform_threads", "Fire de platformă (vârf)"),
                                   (a2, "peak_rss_mb", "RSS proces (MB, vârf)")):
            xs = [j + (i - 1) * width for j in range(len(ns))]
            ys = []
            for n in ns:
                rows = groups.get(("io", ex, n), [])
                ys.append(statistics.mean(float(r[column]) for r in rows) if rows else 0)
            ax.bar(xs, ys, width, color=COLORS[ex], label=LABELS[ex])
            ax.set_ylabel(ylabel), ax.set_xticks(range(len(ns)))
            ax.set_xticklabels([f"{n:,}".replace(",", ".") for n in ns]), ax.set_xlabel("Număr de sarcini")
            ax.set_yscale("log"), ax.grid(True, axis="y", alpha=0.25)
    a1.legend(fontsize=8)
    fig.tight_layout(), save(fig, out), plt.close(fig)


def fig_cpu_throughput(groups, out):
    ns = sizes(groups, "cpu")
    fig, ax = plt.subplots(figsize=(7, 4.2))
    width = 0.27
    for i, ex in enumerate(EXECUTORS):
        xs = [j + (i - 1) * width for j in range(len(ns))]
        ys, es = [], []
        for n in ns:
            mean, sd = stat(groups.get(("cpu", ex, n), []), "throughput_ops")
            ys.append(mean or 0), es.append(sd or 0)
        ax.bar(xs, ys, width, yerr=es, color=COLORS[ex], label=LABELS[ex], capsize=3)
    ax.set_xticks(range(len(ns))), ax.set_xticklabels([f"{n:,}".replace(",", ".") for n in ns])
    ax.set_xlabel("Număr de sarcini"), ax.set_ylabel("Throughput (op/s)")
    ax.set_ylim(0, max(b.get_height() for b in ax.patches) * 1.25)
    ax.legend(ncol=3, loc="upper center", fontsize=8), ax.grid(True, axis="y", alpha=0.25)
    fig.tight_layout(), save(fig, out), plt.close(fig)


def fig_pinning(groups, out):
    entries = []
    for scenario, label, color in (("pin-sync", "synchronized\n(pinning)", "#c0392b"),
                                   ("pin-lock", "ReentrantLock\n(fără pinning)", "#1f6f8b")):
        for (s, ex, n), rows in groups.items():
            if s == scenario:
                mean, sd = stat(rows, "seconds")
                entries.append((label, mean or 0, sd or 0, color, n))
    if not entries:
        return
    fig, ax = plt.subplots(figsize=(5.5, 4))
    ax.bar([e[0] for e in entries], [e[1] for e in entries], yerr=[e[2] for e in entries],
           color=[e[3] for e in entries], capsize=4)
    ax.set_ylabel("Timp total (s)")
    ax.grid(True, axis="y", alpha=0.25)
    fig.tight_layout(), save(fig, out), plt.close(fig)


def main():
    src = Path(sys.argv[1] if len(sys.argv) > 1 else "results/results.csv")
    out = Path(sys.argv[2] if len(sys.argv) > 2 else "figures")
    out.mkdir(parents=True, exist_ok=True)
    groups = load(src)
    fig_io_time(groups, out / "io_timp.png")
    fig_io_resources(groups, out / "io_fire_memorie.png")
    fig_cpu_throughput(groups, out / "cpu_throughput.png")
    fig_pinning(groups, out / "pinning_rezultat.png")
    print("Figuri scrise în", out)


if __name__ == "__main__":
    main()
