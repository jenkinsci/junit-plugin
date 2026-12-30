package hudson.tasks.test;

import edu.hm.hafner.echarts.ChartModelConfiguration;
import edu.hm.hafner.echarts.line.LineSeries;
import edu.hm.hafner.echarts.line.LinesChartModel;
import edu.hm.hafner.echarts.line.LinesDataSet;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.tasks.junit.TrendTestResultSummary;
import io.jenkins.plugins.echarts.JenkinsPalette;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class TestResultTrendChart {
    enum PassedColor {
        GREEN,
        BLUE
    }

    public LinesChartModel create(final List<TrendTestResultSummary> results) {
        return create(results, PassedColor.BLUE);
    }

    public LinesChartModel create(final List<TrendTestResultSummary> results, final PassedColor passedColor) {
        LinesDataSet dataset = new LinesDataSet();
        results.forEach(result ->
                dataset.add(result.getDisplayName(), toDoubleValues(result.toMap()), result.getBuildNumber()));

        return getLinesChartModel(dataset, passedColor);
    }

    public LinesChartModel create(@NonNull final Iterable results, final ChartModelConfiguration configuration) {
        return create(results, configuration, PassedColor.GREEN);
    }

    public LinesChartModel create(
            @NonNull final Iterable results,
            final ChartModelConfiguration configuration,
            final PassedColor passedColor) {
        TestResultTrendSeriesBuilder builder = new TestResultTrendSeriesBuilder();
        LinesDataSet dataSet = builder.createDataSet(configuration, results);

        return getLinesChartModel(dataSet, passedColor);
    }

    public LinesChartModel createFromTestObject(final Iterable results, final ChartModelConfiguration configuration) {
        return createFromTestObject(results, configuration, PassedColor.GREEN);
    }

    public LinesChartModel createFromTestObject(
            final Iterable results, final ChartModelConfiguration configuration, final PassedColor passedColor) {
        TestObjectTrendSeriesBuilder builder = new TestObjectTrendSeriesBuilder();
        LinesDataSet dataSet = builder.createDataSet(configuration, results);

        return getLinesChartModel(dataSet, passedColor);
    }

    private LinesChartModel getLinesChartModel(final LinesDataSet dataSet, final PassedColor passedColor) {
        dataSet.setDecimals(0); // show whole numbers only, even if the values are averaged per day
        LinesChartModel model = new LinesChartModel(dataSet);
        LineSeries passed = new LineSeries(
                "Passed",
                passedColor == PassedColor.BLUE ? JenkinsPalette.BLUE.normal() : JenkinsPalette.GREEN.normal(),
                LineSeries.StackedMode.STACKED,
                LineSeries.FilledMode.FILLED);
        passed.addAll(dataSet.getSeries(TestResultTrendSeriesBuilder.PASSED_KEY));
        model.addSeries(passed);

        LineSeries skipped = new LineSeries(
                "Skipped", JenkinsPalette.GREY.normal(), LineSeries.StackedMode.STACKED, LineSeries.FilledMode.FILLED);
        skipped.addAll(dataSet.getSeries(TestResultTrendSeriesBuilder.SKIPPED_KEY));
        model.addSeries(skipped);

        LineSeries failed = new LineSeries(
                "Failed", JenkinsPalette.RED.normal(), LineSeries.StackedMode.STACKED, LineSeries.FilledMode.FILLED);
        failed.addAll(dataSet.getSeries(TestResultTrendSeriesBuilder.FAILED_KEY));
        model.addSeries(failed);

        return model;
    }

    static Map<String, Double> toDoubleValues(final Map<String, Integer> series) {
        return series.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey, entry -> entry.getValue().doubleValue()));
    }
}
