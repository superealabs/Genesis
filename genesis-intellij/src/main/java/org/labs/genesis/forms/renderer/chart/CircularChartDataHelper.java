package org.labs.genesis.forms.renderer.chart;

import org.labs.genesis.forms.renderer.provider.ChartData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class CircularChartDataHelper {

    static final int MAX_SECTIONS = 12;

    private CircularChartDataHelper() {
    }

    private record Slice(String label, double value) {
    }

    static ChartData prepare(ChartData data) {
        List<Slice> slices = new ArrayList<>();

        double[] values = data.values();

        for (int i = 0; i < values.length; i++) {
            double value = values[i];

            if (!Double.isFinite(value) || value <= 0) {
                continue;
            }

            String label = data.labelAt(i);

            slices.add(new Slice(
                    label == null ? "" : label,
                    value
            ));
        }

        if (slices.size() <= MAX_SECTIONS) {
            return toChartData(slices);
        }

        slices.sort(Comparator.comparingDouble(Slice::value).reversed());

        int keptCount = MAX_SECTIONS - 1;
        int groupedCount = slices.size() - keptCount;

        double othersTotal = slices.stream()
                .skip(keptCount)
                .mapToDouble(Slice::value)
                .sum();

        List<Slice> result = new ArrayList<>();

        result.add(new Slice(getOtherLabel() + " (" + groupedCount + ")", othersTotal));

        result.addAll(slices.subList(0, keptCount));

        return toChartData(result);
    }

    static double[] computeSliceAngles(double[] values, double total) {
        double[] angles = new double[values.length];

        if (!Double.isFinite(total) || total <= 0) {
            return angles;
        }

        for (int i = 0; i < values.length; i++) {
            if (Double.isFinite(values[i]) && values[i] > 0) {
                angles[i] = values[i] / total * 360.0;
            }
        }

        return angles;
    }

    private static ChartData toChartData(List<Slice> slices) {
        List<String> labels = slices.stream()
                .map(Slice::label)
                .toList();

        double[] values = slices.stream()
                .mapToDouble(Slice::value)
                .toArray();

        return ChartData.series(labels, values);
    }

    private static String getOtherLabel() {
        return switch (Locale.getDefault().getLanguage()) {
            case "fr" -> "Autres";
            case "es" -> "Otros";
            case "de" -> "Andere";
            default -> "Other";
        };
    }
}