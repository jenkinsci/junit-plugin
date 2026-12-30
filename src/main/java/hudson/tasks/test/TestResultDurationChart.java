package hudson.tasks.test;

import edu.hm.hafner.echarts.ChartModelConfiguration;
import edu.hm.hafner.echarts.line.LineSeries;
import edu.hm.hafner.echarts.line.LinesChartModel;
import edu.hm.hafner.echarts.line.LinesDataSet;
import hudson.tasks.junit.TestDurationResultSummary;
import io.jenkins.plugins.echarts.JenkinsPalette;
import java.util.List;

public class TestResultDurationChart {

    public LinesChartModel create(List<TestDurationResultSummary> results) {
        LinesDataSet dataset = new LinesDataSet();
        results.forEach(result -> dataset.add(
                result.getDisplayName(), TestResultTrendChart.toDoubleValues(result.toMap()), result.getBuildNumber()));

        return getLinesChartModel(dataset);
    }

    public LinesChartModel create(final Iterable results, final ChartModelConfiguration configuration) {
        TestDurationTrendSeriesBuilder builder = new TestDurationTrendSeriesBuilder();
        LinesDataSet dataSet = builder.createDataSet(configuration, results);

        return getLinesChartModel(dataSet);
    }

    private LinesChartModel getLinesChartModel(LinesDataSet dataSet) {
        dataSet.setDecimals(0); // show whole numbers only, even if the values are averaged per day
        LinesChartModel model = new LinesChartModel(dataSet);

        LineSeries duration = new LineSeries(
                TestDurationTrendSeriesBuilder.SECONDS,
                JenkinsPalette.GREEN.normal(),
                LineSeries.StackedMode.STACKED,
                LineSeries.FilledMode.FILLED);
        duration.addAll(dataSet.getSeries(TestDurationTrendSeriesBuilder.SECONDS));
        model.addSeries(duration);

        return model;
    }
}
