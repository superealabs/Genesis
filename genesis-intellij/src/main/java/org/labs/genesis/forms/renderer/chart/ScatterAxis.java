package org.labs.genesis.forms.renderer.chart;

/** A single scale shared by point positions, grid lines and tick labels. */
final class ScatterAxis {
    final double lower;
    final double upper;
    final double step;

    private ScatterAxis(double lower, double upper, double step) {
        this.lower = lower;
        this.upper = upper;
        this.step = step;
    }

    static ScatterAxis from(double min, double max, int pixels) {
        double low = Math.min(0, min);
        double high = Math.max(0, max);
        if (low == high) high = 1;
        double range = high - low;
        int target = pixels < 180 ? 4 : pixels < 280 ? 5 : pixels < 420 ? 6 : 8;
        double rawStep = range * 1.1 / target;
        double magnitude = Math.pow(10, Math.floor(Math.log10(rawStep)));
        double normalized = rawStep / magnitude;
        double step = (normalized <= 1 ? 1 : normalized <= 2 ? 2 : normalized <= 5 ? 5 : 10) * magnitude;
        double lower = low < 0 ? Math.floor(low / step) * step : 0;
        double upper = high > 0 ? Math.ceil(high / step) * step : 0;
        if (upper <= lower) upper = lower + step;
        return new ScatterAxis(lower, upper, step);
    }

    double position(double value) {
        return (value - lower) / (upper - lower);
    }
}
