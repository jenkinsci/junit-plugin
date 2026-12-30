package io.jenkins.plugins.junit.metrics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.ExtensionList;
import hudson.tasks.junit.JUnitResultArchiver;
import io.jenkins.plugins.metrics.model.MetricsProvider;
import io.jenkins.plugins.metrics.model.TrendChartProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.RealJenkinsExtension;

/**
 * Verifies that the JUnit plugin can be used with and without the optional metrics-aggregation plugin.
 *
 * @author Ullrich Hafner
 */
class OptionalMetricsPluginTest {
    private static final String METRICS_PLUGIN = "metrics-aggregation";

    @RegisterExtension
    private final RealJenkinsExtension jenkins = new RealJenkinsExtension().prepareHomeLazily(true);

    @Test
    void shouldRegisterProvidersIfMetricsPluginIsInstalled() throws Throwable {
        jenkins.then(OptionalMetricsPluginTest::verifyProviders);
    }

    @Test
    void shouldStartWithoutMetricsPlugin() throws Throwable {
        jenkins.omitPlugins(METRICS_PLUGIN);

        jenkins.then(OptionalMetricsPluginTest::verifyMissingMetricsPlugin);
    }

    private static void verifyProviders(final JenkinsRule rule) {
        verifyJUnitPlugin(rule);
        assertNotNull(rule.jenkins.getPluginManager().getPlugin(METRICS_PLUGIN));
        assertEquals(
                1,
                ExtensionList.lookup(MetricsProvider.class).stream()
                        .filter(JUnitMetricsProvider.class::isInstance)
                        .count());
        assertEquals(
                1,
                ExtensionList.lookup(TrendChartProvider.class).stream()
                        .filter(JUnitTrendChartProvider.class::isInstance)
                        .count());
    }

    private static void verifyMissingMetricsPlugin(final JenkinsRule rule) {
        verifyJUnitPlugin(rule);
        assertNull(rule.jenkins.getPluginManager().getPlugin(METRICS_PLUGIN));
    }

    private static void verifyJUnitPlugin(final JenkinsRule rule) {
        assertTrue(rule.jenkins.getPluginManager().getFailedPlugins().isEmpty());
        assertNotNull(rule.jenkins.getPluginManager().getPlugin("junit"));
        assertNotNull(rule.jenkins.getDescriptor(JUnitResultArchiver.class));
    }
}
