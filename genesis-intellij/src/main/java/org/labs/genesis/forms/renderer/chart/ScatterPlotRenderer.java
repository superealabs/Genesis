package org.labs.genesis.forms.renderer.chart;

import org.labs.genesis.forms.renderer.AbstractChartRenderer;
import org.labs.genesis.forms.renderer.provider.ChartData;
import org.labs.genesis.forms.theme.DashboardTheme;

import java.awt.*;
import java.awt.geom.Ellipse2D;

public class ScatterPlotRenderer extends AbstractChartRenderer {

    private static final int GRID_ALPHA = 90;
    private static final int POINT_ALPHA = 220;
    private static final int POINT_BORDER_ALPHA = 120;

    private static final int TINY_POINT_SIZE = 6;
    private static final int COMPACT_POINT_SIZE = 8;
    private static final int MEDIUM_POINT_SIZE = 10;
    private static final int NORMAL_POINT_SIZE = 12;

    // =========================== PAINT ===========================
    @Override
    protected void paintChart(Graphics2D g2, int width, int height) {
        if (width <= 0 || height <= 0) return;

        Graphics2D g = (Graphics2D) g2.create();
        try {
            setupRendering(g);

            ChartData data = getChartData();
            if (isChartDataLoading()) {
                drawEmptyMessage(g, width, height, "Chargement...");
                return;
            }
            String error = getChartDataError();
            if (error != null && !error.isBlank()) {
                drawEmptyMessage(g, width, height, error);
                return;
            }
            if (data == null || !data.hasPoints() || data.points().length == 0) {
                drawEmptyMessage(g, width, height, "Aucune donnée");
                return;
            }

            double[][] points = data.points();
            if (!hasValidPoints(points)) {
                drawEmptyMessage(g, width, height, "Points invalides");
                return;
            }

            boolean tiny = width < 180 || height < 130;
            boolean compact = !tiny && (width < 280 || height < 190);
            boolean medium = !tiny && !compact && (width < 420 || height < 280);
            drawScatterPlot(g, width, height, tiny, compact, medium, points, data.labels());
        } finally {
            g.dispose();
        }
    }

    private boolean hasValidPoints(double[][] points) {
        for (double[] p : points) {
            if (p == null || p.length < 2) return false;
            if (!Double.isFinite(p[0]) || !Double.isFinite(p[1])) return false;
        }
        return true;
    }

    private void setupRendering(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    // =========================== HELPERS ===========================
    private Padding getPadding(boolean tiny, boolean compact, boolean medium) {
        if (tiny) return new Padding(4, 2);
        if (compact) return new Padding(8, 5);
        if (medium) return new Padding(12, 8);
        return new Padding(18, 12);
    }

    private FontSizes getFontSizes(boolean tiny, boolean compact, boolean medium) {
        if (tiny) return new FontSizes(7f, 7f, 0f);
        if (compact) return new FontSizes(8f, 8f, 9f);
        if (medium) return new FontSizes(9f, 9f, 10f);
        return new FontSizes(10f, 10f, 11f);
    }

    private int getPointSize(boolean tiny, boolean compact, boolean medium) {
        if (tiny) return TINY_POINT_SIZE;
        if (compact) return COMPACT_POINT_SIZE;
        if (medium) return MEDIUM_POINT_SIZE;
        return NORMAL_POINT_SIZE;
    }

    private int getBottomLabelSpace(boolean tiny, boolean compact) {
        if (tiny) return 6;
        if (compact) return 26;
        return 38;
    }

    private int getLeftLabelSpace(boolean tiny, boolean compact, boolean medium) {
        if (tiny) return 0;
        if (compact) return 14;
        return medium ? 16 : 22;
    }

    // =========================== MAIN CHART ===========================
    private void drawScatterPlot(Graphics2D g, int width, int height,
                                 boolean tiny, boolean compact, boolean medium,
                                 double[][] points, java.util.List<String> labels) {
        String legendX = getConfigString("legendX", "");
        String legendY = getConfigString("legendY", "");

        boolean showXLegend = !tiny && legendX != null && !legendX.trim().isEmpty();
        boolean showYLegend = !tiny && legendY != null && !legendY.trim().isEmpty();

        Padding pad = getPadding(tiny, compact, medium);
        FontSizes fonts = getFontSizes(tiny, compact, medium);

        Font xFont = g.getFont().deriveFont(Font.PLAIN, fonts.xSize);
        Font yFont = g.getFont().deriveFont(Font.PLAIN, fonts.ySize);
        Font axisFont = g.getFont().deriveFont(Font.PLAIN, fonts.axisSize);

        double[] bounds = calculateBounds(points);
        int plotWidthForCalc = width - pad.horizontal * 2 - 60;
        int plotHeightForCalc = height - pad.vertical * 2 - 60;
        ScatterAxis xAxis = ScatterAxis.from(bounds[0], bounds[1], plotWidthForCalc);
        ScatterAxis yAxis = ScatterAxis.from(bounds[2], bounds[3], plotHeightForCalc);

        FontMetrics yMetrics = g.getFontMetrics(yFont);
        int yAxisWidth = tiny ? 3 : computeYAxisWidth(yMetrics, yAxis);

        FontMetrics xMetrics = g.getFontMetrics(xFont);
        int xAxisHeight = tiny ? 6 : xMetrics.getHeight() + 8;

        int bottomLabelSpace = getBottomLabelSpace(tiny, compact);
        if (showXLegend) {
            bottomLabelSpace += (compact ? 14 : 20);
        }

        int leftLabelSpace = getLeftLabelSpace(tiny, compact, medium);
        if (showYLegend) {
            leftLabelSpace += (compact ? 10 : 16);
        }

        int plotX = pad.horizontal + yAxisWidth + leftLabelSpace;
        int plotY = pad.vertical;
        int plotWidth = width - plotX - pad.horizontal;
        int plotHeight = height - plotY - xAxisHeight - bottomLabelSpace - pad.vertical;

        if (plotWidth <= 20 || plotHeight <= 20) {
            drawEmptyMessage(g, width, height, "");
            return;
        }

        if (!tiny) {
            drawHorizontalGrid(g, plotX, plotY, plotWidth, plotHeight, yAxis);
            if (!compact) {
                drawVerticalGrid(g, plotX, plotY, plotWidth, plotHeight, xAxis);
            }
        }

        drawAxes(g, plotX, plotY, plotWidth, plotHeight);

        if (!tiny) {
            drawYAxisTicks(g, plotX, plotY, plotHeight, yAxis, yFont);
            drawXAxisTicks(g, plotX, plotY, plotWidth, plotHeight, xAxis, xFont);

            if (showYLegend) {
                drawYAxisLabel(g, legendY, pad.horizontal, plotY, plotHeight, axisFont);
            }
            if (showXLegend) {
                int labelY = plotY + plotHeight + xAxisHeight + (compact ? 12 : 18);
                drawXAxisLabel(g, legendX, plotX, labelY, plotWidth, axisFont);
            }
        }

        drawPoints(g, points, plotX, plotY, plotWidth, plotHeight, xAxis, yAxis,
                tiny, compact, medium, labels);
    }

    // =========================== BOUNDS CALCULATION ===========================
    private double[] calculateBounds(double[][] points) {
        double xMin = Double.POSITIVE_INFINITY;
        double xMax = Double.NEGATIVE_INFINITY;
        double yMin = Double.POSITIVE_INFINITY;
        double yMax = Double.NEGATIVE_INFINITY;

        for (double[] p : points) {
            if (p[0] < xMin) xMin = p[0];
            if (p[0] > xMax) xMax = p[0];
            if (p[1] < yMin) yMin = p[1];
            if (p[1] > yMax) yMax = p[1];
        }

        return new double[]{xMin, xMax, yMin, yMax};
    }

    private int computeYAxisWidth(FontMetrics metrics, ScatterAxis axis) {
        int maxW = 0;
        for (double v = axis.lower; v <= axis.upper + axis.step * 0.001; v += axis.step) {
            maxW = Math.max(maxW, metrics.stringWidth(formatValue(v)));
        }
        return Math.max(26, maxW + 10);
    }

    // =========================== GRID & AXES ===========================
    private void drawHorizontalGrid(Graphics2D g, int x, int y, int width, int height,
                                    ScatterAxis axis) {
        Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{3f, 3f}, 0f));
        g.setColor(withAlpha(DashboardTheme.BORDER, GRID_ALPHA));
        for (double v = axis.lower; v <= axis.upper + axis.step * 0.001; v += axis.step) {
            double ratio = axis.position(v);
            int lineY = y + height - (int) Math.round(height * ratio);
            g.drawLine(x, lineY, x + width, lineY);
        }
        g.setStroke(old);
    }

    private void drawVerticalGrid(Graphics2D g, int x, int y, int width, int height,
                                  ScatterAxis axis) {
        Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, new float[]{3f, 3f}, 0f));
        g.setColor(withAlpha(DashboardTheme.BORDER, GRID_ALPHA));
        for (double v = axis.lower; v <= axis.upper + axis.step * 0.001; v += axis.step) {
            double ratio = axis.position(v);
            int lineX = x + (int) Math.round(width * ratio);
            g.drawLine(lineX, y, lineX, y + height);
        }
        g.setStroke(old);
    }

    private void drawAxes(Graphics2D g, int x, int y, int width, int height) {
        g.setColor(DashboardTheme.BORDER);
        Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(1f));
        g.drawLine(x, y, x, y + height);
        g.drawLine(x, y + height, x + width, y + height);
        g.setStroke(old);
    }

    // =========================== TICKS ===========================
    private void drawYAxisTicks(Graphics2D g, int plotX, int plotY, int plotHeight,
                                ScatterAxis axis, Font font) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        for (double v = axis.lower; v <= axis.upper + axis.step * 0.001; v += axis.step) {
            double ratio = axis.position(v);
            int y = plotY + plotHeight - (int) Math.round(plotHeight * ratio);
            g.setColor(DashboardTheme.BORDER);
            g.drawLine(plotX - 4, y, plotX, y);
            String text = formatValue(v);
            int textX = plotX - 7 - fm.stringWidth(text);
            int textY = y - fm.getHeight() / 2 + fm.getAscent();
            g.setColor(DashboardTheme.TEXT_MUTED);
            g.drawString(text, textX, textY);
        }
    }

    private void drawXAxisTicks(Graphics2D g, int plotX, int plotY, int plotWidth, int plotHeight,
                                ScatterAxis axis, Font font) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int axisY = plotY + plotHeight;
        for (double v = axis.lower; v <= axis.upper + axis.step * 0.001; v += axis.step) {
            double ratio = axis.position(v);
            int x = plotX + (int) Math.round(plotWidth * ratio);
            g.setColor(DashboardTheme.BORDER);
            g.drawLine(x, axisY, x, axisY + 4);
            String text = formatValue(v);
            int textX = x - fm.stringWidth(text) / 2;
            int textY = axisY + fm.getAscent() + 6;
            g.setColor(DashboardTheme.TEXT_MUTED);
            g.drawString(text, textX, textY);
        }
    }

    // =========================== LABELS ===========================
    private void drawXAxisLabel(Graphics2D g, String text, int x, int y, int width, Font font) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int textX = x + (width - fm.stringWidth(text)) / 2;
        g.setColor(DashboardTheme.TEXT_MUTED);
        g.drawString(text, textX, y);
    }

    private void drawYAxisLabel(Graphics2D g, String text, int x, int y, int height, Font font) {
        Graphics2D rotated = (Graphics2D) g.create();
        try {
            rotated.setFont(font);
            FontMetrics fm = rotated.getFontMetrics();
            int centerY = y + height / 2;
            rotated.rotate(-Math.PI / 2);
            rotated.setColor(DashboardTheme.TEXT_MUTED);
            int textX = -centerY - fm.stringWidth(text) / 2;
            int textY = x + fm.getAscent();
            rotated.drawString(text, textX, textY);
        } finally {
            rotated.dispose();
        }
    }

    // =========================== POINTS ===========================
    private void drawPoints(Graphics2D g, double[][] points, int plotX, int plotY,
                            int plotWidth, int plotHeight,
                            ScatterAxis xAxis, ScatterAxis yAxis,
                            boolean tiny, boolean compact, boolean medium, java.util.List<String> labels) {
        int size = getPointSize(tiny, compact, medium);
        Color pointColor = withAlpha(DashboardTheme.ACCENT, POINT_ALPHA);
        Color borderColor = withAlpha(DashboardTheme.ACCENT, POINT_BORDER_ALPHA);

        for (int index = 0; index < points.length; index++) {
            double[] p = points[index];
            double xRatio = xAxis.position(p[0]);
            double yRatio = yAxis.position(p[1]);

            // Clamp values to stay within bounds
            xRatio = Math.max(0, Math.min(1, xRatio));
            yRatio = Math.max(0, Math.min(1, yRatio));

            double cx = plotX + plotWidth * xRatio;
            double cy = plotY + plotHeight - plotHeight * yRatio;
            double px = cx - size / 2.0;
            double py = cy - size / 2.0;

            Ellipse2D ellipse = new Ellipse2D.Double(px, py, size, size);
            g.setColor(pointColor);
            g.fill(ellipse);

            if (!tiny) {
                Stroke old = g.getStroke();
                g.setStroke(new BasicStroke(1f));
                g.setColor(borderColor);
                g.draw(ellipse);
                g.setStroke(old);
                if (index < labels.size() && !labels.get(index).isBlank()) {
                    g.setColor(DashboardTheme.TEXT_MUTED);
                    g.drawString(labels.get(index), (int) (cx + size / 2.0 + 2), (int) (cy - size / 2.0));
                }
            }
        }
    }

    // =========================== UTILITIES ===========================
    private Color withAlpha(Color base, int alpha) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha);
    }

    private String formatValue(double value) {
        if (value == (long) value) {
            long longValue = (long) value;
            if (longValue >= 1_000_000_000) {
                return String.format("%.1fB", longValue / 1_000_000_000.0);
            } else if (longValue >= 1_000_000) {
                return String.format("%.1fM", longValue / 1_000_000.0);
            } else if (longValue >= 1_000) {
                return String.format("%.1fK", longValue / 1_000.0);
            }
            return Long.toString(longValue);
        }
        return String.format("%.1f", value);
    }

    protected void drawEmptyMessage(Graphics2D g, int width, int height, String msg) {
        g.setColor(DashboardTheme.TEXT_MUTED);
        g.setFont(g.getFont().deriveFont(Font.PLAIN, 14f));
        FontMetrics fm = g.getFontMetrics();
        String text = msg == null || msg.isBlank() ? "Données insuffisantes" : msg;
        int x = (width - fm.stringWidth(text)) / 2;
        int y = (height - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(text, x, y);
    }

    // =========================== INNER CLASSES ===========================
    private static class Padding {
        final int horizontal, vertical;
        Padding(int h, int v) { horizontal = h; vertical = v; }
    }

    private static class FontSizes {
        final float xSize, ySize, axisSize;
        FontSizes(float x, float y, float a) { xSize = x; ySize = y; axisSize = a; }
    }
}