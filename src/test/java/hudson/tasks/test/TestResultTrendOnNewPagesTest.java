package hudson.tasks.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;

import hudson.FilePath;
import hudson.model.FreeStyleProject;
import hudson.model.User;
import hudson.tasks.junit.JUnitResultArchiver;
import java.util.Map;
import jenkins.model.Jenkins;
import jenkins.model.experimentalflags.UserExperimentalFlagsProperty;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.MockAuthorizationStrategy;
import org.jvnet.hudson.test.TouchBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * The Trends tab of the metrics-aggregation plugin shows the trend of the test results on the new build page, and the
 * build page shows the aggregated test result. If the new job page and the new build page are on, the job page has
 * neither the trend nor the latest aggregated test result. Other job pages keep both.
 */
@WithJenkins
class TestResultTrendOnNewPagesTest {
    private static final String TREND_CHART = ".echarts-trend";
    private static final String LATEST_AGGREGATED = "Latest Aggregated Test Result";

    private JenkinsRule j;
    private FreeStyleProject project;

    @BeforeEach
    void setUp(JenkinsRule rule) throws Exception {
        j = rule;
        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());
        j.jenkins.setAuthorizationStrategy(new MockAuthorizationStrategy()
                .grant(Jenkins.ADMINISTER)
                .everywhere()
                .to("alice"));
        project = j.createFreeStyleProject();
        project.getBuildersList().add(new TouchBuilder());
        project.getPublishersList().add(new JUnitResultArchiver("x.xml"));
        project.getPublishersList().add(new AggregatedTestResultPublisher(null));
        FilePath report = j.jenkins.getWorkspaceFor(project).child("x.xml");
        report.write("<testsuite><testcase classname='A' name='a'/></testsuite>", null);
        j.buildAndAssertSuccess(project);
        j.buildAndAssertSuccess(project);
    }

    @Test
    void newJobAndBuildPagesHaveNoTrendOnJobPage() throws Exception {
        HtmlPage page = getJobPage("true", "true");
        assertThat(page.querySelectorAll(TREND_CHART), empty());
        assertThat(page.asNormalizedText(), not(containsString(LATEST_AGGREGATED)));
    }

    @Test
    void newJobPageWithClassicBuildPageHasTrend() throws Exception {
        HtmlPage page = getJobPage("true", "false");
        assertThat(page.querySelectorAll(TREND_CHART), hasSize(1));
        assertThat(page.asNormalizedText(), containsString(LATEST_AGGREGATED));
    }

    @Test
    void classicJobPageHasTrend() throws Exception {
        HtmlPage page = getJobPage("false", "false");
        assertThat(page.querySelectorAll(TREND_CHART), hasSize(1));
        assertThat(page.asNormalizedText(), containsString(LATEST_AGGREGATED));
    }

    private HtmlPage getJobPage(String newJobPage, String newBuildPage) throws Exception {
        User.getById("alice", true)
                .addProperty(new UserExperimentalFlagsProperty(
                        Map.of("new-job-page.flag", newJobPage, "new-build-page.flag", newBuildPage)));
        try (JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false)) {
            wc.login("alice");
            return wc.goTo(project.getUrl());
        }
    }
}
