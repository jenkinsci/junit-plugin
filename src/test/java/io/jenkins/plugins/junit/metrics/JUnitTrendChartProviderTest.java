package io.jenkins.plugins.junit.metrics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import edu.hm.hafner.echarts.ChartModelConfiguration;
import hudson.model.Run;
import hudson.tasks.test.AbstractTestResultAction;
import hudson.tasks.test.TestResult;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Tests the class {@link JUnitTrendChartProvider}.
 *
 * @author Ullrich Hafner
 */
class JUnitTrendChartProviderTest {
    @Test
    void shouldUseIdAndNameOfTests() {
        var provider = new JUnitTrendChartProvider();

        assertEquals(JUnitMetricsProvider.ID, provider.getId());
        assertEquals(Messages.JUnit_displayName(), provider.getDisplayName());
    }

    @Test
    void shouldHaveNoChartsWithoutResults() {
        assertTrue(new JUnitTrendChartProvider().createCharts(mock(Run.class)).isEmpty());
    }

    @Test
    void shouldHaveNoChartsForResultsOfSingleBuild() {
        var action = createAction();
        var run = createRun(action);
        doReturn(null).when(action).getPreviousResult(any(), anyBoolean());

        assertTrue(new JUnitTrendChartProvider().createCharts(run).isEmpty());
    }

    @Test
    void shouldCreateChartsOfTestResultsAndDuration() {
        var charts = new JUnitTrendChartProvider().createCharts(createRun(createAction()));

        assertEquals(2, charts.size());
        var results = charts.get(0);
        assertEquals("tests", results.getId());
        assertEquals(Messages.JUnit_testResults(), results.getDisplayName());
        assertTrue(results.isVisibleByDefault());
        assertEquals(Optional.of("testReport"), results.getUrl());
        var duration = charts.get(1);
        assertEquals("duration", duration.getId());
        assertEquals(Messages.JUnit_testDuration(), duration.getDisplayName());
        assertFalse(duration.isVisibleByDefault());
        assertEquals(Optional.of("testReport"), duration.getUrl());
    }

    @Test
    void shouldCreateModelOfDuration() {
        var action = createAction();
        var testResult = mock(TestResult.class);
        when(testResult.getDuration()).thenReturn(42.5f);
        doReturn(testResult).when(action).getResult();
        var run = createRun(action);
        when(run.getNumber()).thenReturn(7);
        when(run.getDisplayName()).thenReturn("#7");

        var model = new JUnitTrendChartProvider().createCharts(run).get(1).createModel(new ChartModelConfiguration());

        assertTrue(model.contains("\"Seconds\""), model);
        assertTrue(model.contains("[42.0]"), model);
        assertTrue(model.contains("\"#7\""), model);
    }

    @Test
    void shouldSkipResultsThatAreNoTestObjects() {
        var action = createAction();
        doReturn("no test object").when(action).getResult();
        var run = createRun(action);

        var model = new JUnitTrendChartProvider().createCharts(run).get(1).createModel(new ChartModelConfiguration());

        assertFalse(model.contains("Seconds"), model);
    }

    private AbstractTestResultAction<?> createAction() {
        AbstractTestResultAction<?> action = mock(AbstractTestResultAction.class);
        when(action.getUrlName()).thenReturn("testReport");
        return action;
    }

    private Run<?, ?> createRun(final AbstractTestResultAction<?> action) {
        Run<?, ?> run = mock(Run.class);
        when(run.getAction(AbstractTestResultAction.class)).thenReturn(action);
        action.run = run;
        AbstractTestResultAction<?> previous = mock(AbstractTestResultAction.class);
        previous.run = mock(Run.class);
        doReturn(previous).when(action).getPreviousResult(any(), anyBoolean());
        return run;
    }
}
