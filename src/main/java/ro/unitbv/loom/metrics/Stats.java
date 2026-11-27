package ro.unitbv.loom.metrics;

import java.util.List;

/** Statistici descriptive minimale. */
public final class Stats {

    private Stats() {}

    public static double mean(List<Double> values) {
        if (values.isEmpty()) {
            return Double.NaN;
        }
        double sum = 0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    /** Abaterea standard de eșantion (n-1); 0 pentru mai puțin de două valori. */
    public static double stdDev(List<Double> values) {
        if (values.size() < 2) {
            return 0.0;
        }
        double mean = mean(values);
        double sumSquares = 0;
        for (double v : values) {
            sumSquares += (v - mean) * (v - mean);
        }
        return Math.sqrt(sumSquares / (values.size() - 1));
    }
}
