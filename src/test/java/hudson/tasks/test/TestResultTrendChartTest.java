package hudson.tasks.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import edu.hm.hafner.echarts.Build;
import edu.hm.hafner.echarts.BuildResult;
import edu.hm.hafner.echarts.ChartModelConfiguration;
import edu.hm.hafner.echarts.line.LineSeries;
import hudson.tasks.junit.TestDurationResultSummary;
import hudson.tasks.junit.TestResultSummary;
import hudson.tasks.junit.TrendTestResultSummary;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TestResultTrendChartTest {

    @Test
    void shouldUseCssColorsInChars() {
        var chart = new TestResultTrendChart();

        var summary = mock(TrendTestResultSummary.class);

        when(summary.getBuildNumber()).thenReturn(1);
        when(summary.getDisplayName()).thenReturn("test");
        when(summary.toMap()).thenReturn(Map.of("passed", 1, "failed", 2, "skipped", 3, "total", 6));

        var greenModel = chart.create(List.of(summary), TestResultTrendChart.PassedColor.GREEN);
        verifyColors(greenModel.getSeries(), "--green");

        var blueModel = chart.create(List.of(summary), TestResultTrendChart.PassedColor.BLUE);
        verifyColors(blueModel.getSeries(), "--blue");
    }

    @Test
    void shouldCreateTrendOfTestResults() {
        var model = new TestResultTrendChart()
                .create(List.of(
                        new TrendTestResultSummary(1, new TestResultSummary(2, 3, 1, 6)),
                        new TrendTestResultSummary(2, new TestResultSummary(0, 1, 9, 10))));

        assertEquals(List.of("#1", "#2"), model.getDomainAxisLabels());
        verifySeries(model.getSeries().get(0), "Passed", 1.0, 9.0);
        verifySeries(model.getSeries().get(1), "Skipped", 3.0, 1.0);
        verifySeries(model.getSeries().get(2), "Failed", 2.0, 0.0);
    }

    @Test
    void shouldShowWholeNumbersForAveragePerDay() {
        var configuration = ChartModelConfiguration.fromJson("{\"buildAsDomain\": \"false\"}");
        var model = new TestResultTrendChart()
                .create(List.of(createResult(2, 10, 1), createResult(1, 11, 2)), configuration);

        assertEquals(1, model.getDomainAxisLabels().size());
        verifySeries(model.getSeries().get(0), "Passed", 9.0);
        verifySeries(model.getSeries().get(2), "Failed", 2.0);
    }

    @Test
    void shouldCreateTrendOfDuration() {
        var model = new TestResultDurationChart()
                .create(List.of(new TestDurationResultSummary(1, 12.7f), new TestDurationResultSummary(2, 3f)));

        assertEquals(List.of("#1", "#2"), model.getDomainAxisLabels());
        verifySeries(model.getSeries().get(0), "Seconds", 12.0, 3.0);
    }

    @Test
    void shouldCreateTrendOfDurationPerBuild() {
        var model = new TestResultDurationChart()
                .create(List.of(createDuration(2, 13.2f), createDuration(1, 12.7f)), new ChartModelConfiguration());

        assertEquals(List.of("#1", "#2"), model.getDomainAxisLabels());
        verifySeries(model.getSeries().get(0), "Seconds", 12.0, 13.0);
    }

    @Test
    void shouldRoundAverageDurationPerDay() {
        var configuration = ChartModelConfiguration.fromJson("{\"buildAsDomain\": \"false\"}");
        var model = new TestResultDurationChart()
                .create(List.of(createDuration(2, 13.2f), createDuration(1, 12.7f)), configuration);

        assertEquals(1, model.getDomainAxisLabels().size());
        verifySeries(model.getSeries().get(0), "Seconds", 13.0);
    }

    private BuildResult<TestObject> createDuration(int buildNumber, float duration) {
        TestObject testObject = mock(TestObject.class);
        when(testObject.getDuration()).thenReturn(duration);
        return new BuildResult<>(new Build(buildNumber, "#" + buildNumber, 1_000_000), testObject);
    }

    private BuildResult<AbstractTestResultAction<?>> createResult(int buildNumber, int total, int failed) {
        AbstractTestResultAction<?> action = mock(AbstractTestResultAction.class);
        when(action.getTotalCount()).thenReturn(total);
        when(action.getFailCount()).thenReturn(failed);
        return new BuildResult<>(new Build(buildNumber, "#" + buildNumber, 1_000_000), action);
    }

    private void verifySeries(LineSeries series, String name, Double... values) {
        assertEquals(name, series.getName());
        assertEquals(List.of(values), series.getData());
    }

    private void verifyColors(List<LineSeries> series, String passed) {
        assertEquals(passed, series.get(0).getItemStyle().getColor());
        assertEquals("--medium-grey", series.get(1).getItemStyle().getColor());
        assertEquals("--red", series.get(2).getItemStyle().getColor());
    }
}
