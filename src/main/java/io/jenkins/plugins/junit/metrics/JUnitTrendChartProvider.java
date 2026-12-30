package io.jenkins.plugins.junit.metrics;

import edu.hm.hafner.echarts.BuildResult;
import edu.hm.hafner.echarts.ChartModelConfiguration;
import edu.hm.hafner.echarts.line.LinesChartModel;
import hudson.Extension;
import hudson.model.Run;
import hudson.tasks.test.AbstractTestResultAction;
import hudson.tasks.test.TestObject;
import hudson.tasks.test.TestResultActionIterable;
import hudson.tasks.test.TestResultDurationChart;
import hudson.tasks.test.TestResultTrendChart;
import io.jenkins.plugins.metrics.model.TrendChartDefinition;
import io.jenkins.plugins.metrics.model.TrendChartProvider;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

/**
 * Provides the trend charts of the JUnit plugin: the number of passed, skipped, and failed tests (the same chart as the
 * test result trend of the JUnit plugin on the page of the job) and the duration of the tests (the same chart as in the
 * history of the test results). Only the chart of the test results is shown by default.
 *
 * <p>
 * This extension is optional: it is available only if the metrics-aggregation plugin is installed.
 * </p>
 *
 * @author Ullrich Hafner
 */
@Extension(optional = true)
public class JUnitTrendChartProvider extends TrendChartProvider {
    static final String CHART_ID = "tests";
    static final String DURATION_ID = "duration";

    @Override
    public String getId() {
        return JUnitMetricsProvider.ID;
    }

    @Override
    public String getDisplayName() {
        return Messages.JUnit_displayName();
    }

    @Override
    public List<TrendChartDefinition> createCharts(final Run<?, ?> run) {
        return Optional.ofNullable(run.getAction(AbstractTestResultAction.class))
                .filter(action -> hasMultipleResults(new TestResultActionIterable(action)))
                .map(this::createCharts)
                .orElse(List.of());
    }

    private List<TrendChartDefinition> createCharts(final AbstractTestResultAction<?> action) {
        var results = new TrendChartDefinition(
                CHART_ID,
                Messages.JUnit_testResults(),
                configuration ->
                        new TestResultTrendChart().create(new TestResultActionIterable(action), configuration));
        var duration = new TrendChartDefinition(
                        DURATION_ID,
                        Messages.JUnit_testDuration(),
                        configuration -> createDurationModel(action, configuration))
                .hiddenByDefault();
        return List.of(withUrl(results, action), withUrl(duration, action));
    }

    // the duration chart of the JUnit plugin fails for an empty history
    private LinesChartModel createDurationModel(
            final AbstractTestResultAction<?> action, final ChartModelConfiguration configuration) {
        var history = createTestObjectHistory(action);
        if (history.iterator().hasNext()) {
            return new TestResultDurationChart().create(history, configuration);
        }
        return new LinesChartModel();
    }

    private TrendChartDefinition withUrl(final TrendChartDefinition chart, final AbstractTestResultAction<?> action) {
        return Optional.ofNullable(action.getUrlName()).map(chart::withUrl).orElse(chart);
    }

    /**
     * Creates the history of the test results that the duration chart expects: the results of the actions are test
     * objects. The history is evaluated lazily, so only the builds of the chart are loaded.
     *
     * @param action the test result action of the build to start with
     * @return the history of the test results
     */
    private Iterable<BuildResult<TestObject>> createTestObjectHistory(final AbstractTestResultAction<?> action) {
        var history = new TestResultActionIterable(action);
        return () -> StreamSupport.stream(history.spliterator(), false)
                .flatMap(result -> asTestObject(result).stream())
                .iterator();
    }

    private Optional<BuildResult<TestObject>> asTestObject(final BuildResult<AbstractTestResultAction<?>> result) {
        if (result.getResult().getResult() instanceof TestObject testObject) {
            return Optional.of(new BuildResult<>(result.getBuild(), testObject));
        }
        return Optional.empty();
    }
}
