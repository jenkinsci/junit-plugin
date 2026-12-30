package io.jenkins.plugins.junit.metrics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import edu.hm.hafner.coverage.FileNode;
import edu.hm.hafner.coverage.Metric;
import edu.hm.hafner.coverage.Node;
import edu.hm.hafner.coverage.Rate;
import edu.hm.hafner.coverage.Value;
import edu.hm.hafner.util.FilteredLog;
import hudson.model.Run;
import hudson.tasks.junit.CaseResult;
import hudson.tasks.junit.CaseResult.Status;
import hudson.tasks.junit.SuiteResult;
import hudson.tasks.junit.TestResult;
import hudson.tasks.junit.TestResultAction;
import io.jenkins.plugins.metrics.model.MetricsProvider;
import io.jenkins.plugins.util.JenkinsFacade;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Tests the class {@link JUnitMetricsProvider}.
 *
 * @author Ullrich Hafner
 */
class JUnitMetricsProviderTest {
    private static final String FOO_TEST = "edu.hm.hafner.FooTest";
    private static final String BAR_TEST = "edu.hm.hafner.BarTest";

    @Test
    void shouldProvideTests() {
        var provider = new JUnitMetricsProvider();

        assertEquals("junit", provider.getId());
        assertEquals(Messages.JUnit_displayName(), provider.getDisplayName());
        assertEquals(Set.of(Metric.TESTS, Metric.TEST_SUCCESS_RATE), provider.getProvidedMetrics());
    }

    @Test
    void shouldCreateEmptyTreeWithoutResults() {
        assertTrue(createTree(createRun()).getAllFileNodes().isEmpty());
    }

    @Test
    void shouldCountTestsOfEachTestClass() {
        var first = createAction(createSuite(FOO_TEST, FOO_TEST, FOO_TEST + "$NestedTest"), createSuite(BAR_TEST));
        var second = createAction(createSuite(FOO_TEST));

        var files = createTree(createRun(first, second)).getAllFileNodes();

        assertEquals(
                List.of("edu/hm/hafner/BarTest.java", "edu/hm/hafner/FooTest.java"),
                files.stream().map(FileNode::getRelativePath).toList());
        assertEquals(
                List.of("BarTest.java", "FooTest.java"),
                files.stream().map(FileNode::getName).toList());
        assertEquals(Optional.of(new Value(Metric.TESTS, 1)), files.get(0).getValue(Metric.TESTS));
        assertEquals(Optional.of(new Value(Metric.TESTS, 4)), files.get(1).getValue(Metric.TESTS));
    }

    @Test
    void shouldComputeSuccessRateWithoutSkippedTests() {
        var suite = createSuite(
                createCase(FOO_TEST, Status.PASSED),
                createCase(FOO_TEST, Status.PASSED),
                createCase(FOO_TEST, Status.PASSED),
                createCase(FOO_TEST, Status.FAILED),
                createCase(FOO_TEST, Status.SKIPPED),
                createCase(BAR_TEST, Status.SKIPPED));

        var tree = createTree(createRun(createAction(suite)));

        var successRate = Optional.of(new Rate(Metric.TEST_SUCCESS_RATE, 3, 4));
        var bar = tree.getAllFileNodes().get(0);
        assertEquals(Optional.of(new Value(Metric.TESTS, 1)), bar.getValue(Metric.TESTS));
        assertTrue(bar.getValue(Metric.TEST_SUCCESS_RATE).isEmpty());
        var foo = tree.getAllFileNodes().get(1);
        assertEquals(Optional.of(new Value(Metric.TESTS, 5)), foo.getValue(Metric.TESTS));
        assertEquals(successRate, foo.getValue(Metric.TEST_SUCCESS_RATE));
        assertEquals(successRate, tree.getValue(Metric.TEST_SUCCESS_RATE));
    }

    @Test
    void shouldSkipTestsWithoutClassName() {
        var suite = createSuite(createCase("", Status.PASSED), createCase(null, Status.PASSED));

        assertTrue(createTree(createRun(createAction(suite))).getAllFileNodes().isEmpty());
    }

    @Test
    void shouldKeepResultsIfOtherProvidersReportNoTests() {
        var run = createRun(createAction(createSuite(FOO_TEST)));

        var files = createTree(run, mock(MetricsProvider.class)).getAllFileNodes();

        assertEquals(1, files.size());
        assertEquals(Optional.of(new Value(Metric.TESTS, 1)), files.get(0).getValue(Metric.TESTS));
    }

    @Test
    void shouldSkipResultsIfOtherProviderReportsTests() {
        var run = createRun(createAction(createSuite(FOO_TEST)));
        var coverage = mock(MetricsProvider.class);
        when(coverage.getDisplayName()).thenReturn("Coverage");
        when(coverage.reportsMetric(run, Metric.TESTS)).thenReturn(true);
        var log = new FilteredLog("Errors");

        var tree = createProvider(coverage).createTree(run, log);

        assertTrue(tree.getAllFileNodes().isEmpty());
        assertEquals(1, log.getInfoMessages().size());
        assertTrue(log.getInfoMessages().get(0).contains("'Coverage'"));
    }

    @Test
    void shouldCreatePathOfTestClass() {
        assertEquals("edu/hm/hafner/FooTest.java", JUnitMetricsProvider.getPath(FOO_TEST));
        assertEquals("edu/hm/hafner/FooTest.java", JUnitMetricsProvider.getPath(FOO_TEST + "$Inner$Deeper"));
        assertEquals("FooTest.java", JUnitMetricsProvider.getPath("FooTest"));
    }

    private Node createTree(final Run<?, ?> run, final MetricsProvider... others) {
        return createProvider(others).createTree(run, new FilteredLog("Errors"));
    }

    private JUnitMetricsProvider createProvider(final MetricsProvider... others) {
        var jenkins = mock(JenkinsFacade.class);
        var provider = new JUnitMetricsProvider(jenkins);
        var providers = new ArrayList<MetricsProvider>(List.of(others));
        providers.add(provider);
        when(jenkins.getExtensionsFor(MetricsProvider.class)).thenReturn(providers);
        return provider;
    }

    private Run<?, ?> createRun(final TestResultAction... actions) {
        Run<?, ?> run = mock(Run.class);
        when(run.getActions(TestResultAction.class)).thenReturn(List.of(actions));
        return run;
    }

    private TestResultAction createAction(final SuiteResult... suites) {
        var result = mock(TestResult.class);
        when(result.getSuites()).thenReturn(List.of(suites));
        var action = mock(TestResultAction.class);
        when(action.getResult()).thenReturn(result);
        return action;
    }

    private SuiteResult createSuite(final String... classNames) {
        return createSuite(Arrays.stream(classNames)
                .map(className -> createCase(className, Status.PASSED))
                .toArray(CaseResult[]::new));
    }

    private SuiteResult createSuite(final CaseResult... cases) {
        var suite = mock(SuiteResult.class);
        when(suite.getCases()).thenReturn(List.of(cases));
        return suite;
    }

    private CaseResult createCase(final String className, final Status status) {
        var testCase = mock(CaseResult.class);
        when(testCase.getClassName()).thenReturn(className);
        when(testCase.isPassed()).thenReturn(status == Status.PASSED);
        when(testCase.isFailed()).thenReturn(status == Status.FAILED);
        return testCase;
    }
}
