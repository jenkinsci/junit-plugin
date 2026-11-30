package hudson.tasks.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.model.Run;
import hudson.tasks.junit.JUnitResultArchiver;
import hudson.tasks.junit.TestResultAction;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.TouchBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class TestResultTabTest {
    @Test
    void showsTheTestResultsAsTransientTab(JenkinsRule rule) throws Exception {
        FreeStyleProject p = rule.createFreeStyleProject();
        p.getBuildersList().add(new TouchBuilder());
        p.getPublishersList().add(new JUnitResultArchiver("x.xml"));
        rule.jenkins
                .getWorkspaceFor(p)
                .child("x.xml")
                .write(
                        "<testsuite>"
                                + "<testcase classname='A' name='passes'/>"
                                + "<testcase classname='A' name='fails'><failure/></testcase>"
                                + "</testsuite>",
                        null);
        FreeStyleBuild build = rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0));

        TestResultAction action = build.getAction(TestResultAction.class);
        // the action is not shown by itself, as it would be shown after all transient tabs
        assertNull(action.getIconFileName());
        assertThat(build.getRunTabs(), not(hasItem(instanceOf(AbstractTestResultAction.class))));

        List<TestResultTab> tabs = testResultTabs(build);
        assertThat(tabs, hasSize(1));
        TestResultTab tab = tabs.get(0);
        assertSame(action, tab.getAction());
        assertEquals("testReport", tab.getUrlName());
        assertEquals(action.getDisplayName(), tab.getDisplayName());
        assertEquals("symbol-checkbox-outline plugin-ionicons-api", tab.getIconFileName());
        assertEquals("1", tab.getBadge().getText());

        JenkinsRule.WebClient wc = rule.createWebClient();
        // the pages of the test results are still served by the action
        assertThat(wc.getPage(build, "testReport/").asNormalizedText(), containsString("fails"));
        // and the classic build page still links to them
        assertThat(
                wc.getPage(build).getAnchors().stream()
                        .map(anchor -> anchor.getHrefAttribute())
                        .toList(),
                hasItem(containsString("testReport")));
    }

    @Test
    void showsActionsWithAnIconByThemselves(JenkinsRule rule) throws Exception {
        FreeStyleProject p = rule.createFreeStyleProject();
        FreeStyleBuild build = rule.buildAndAssertSuccess(p);
        CustomTestResultAction action = new CustomTestResultAction();
        build.addAction(action);

        assertThat(testResultTabs(build), empty());
        assertThat(build.getRunTabs(), hasItem(action));
    }

    private static List<TestResultTab> testResultTabs(Run<?, ?> build) {
        return build.getRunTabs().stream()
                .filter(TestResultTab.class::isInstance)
                .map(TestResultTab.class::cast)
                .toList();
    }

    // Like the actions of other plugins that override the icon
    private static final class CustomTestResultAction extends AbstractTestResultAction<CustomTestResultAction> {

        @Override
        public String getIconFileName() {
            return "symbol-custom";
        }

        @Override
        public int getFailCount() {
            return 0;
        }

        @Override
        public int getTotalCount() {
            return 1;
        }

        @Override
        public Object getResult() {
            return null;
        }
    }
}
