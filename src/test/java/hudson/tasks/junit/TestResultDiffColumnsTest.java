package hudson.tasks.junit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.tasks.test.helper.WebClientFactory;
import java.io.IOException;
import java.util.List;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlTable;
import org.htmlunit.html.HtmlTableCell;
import org.htmlunit.html.HtmlTableRow;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.Issue;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.TestBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * Verifies the sortable Diff columns of the "All Tests" table.
 */
@WithJenkins
class TestResultDiffColumnsTest {

    private static final String FIRST_BUILD = "<testsuites>"
            + "<testsuite name='demo.Alpha' tests='3' failures='1' errors='0' skipped='0'>"
            + "<testcase classname='demo.Alpha' name='a1' time='0.1'><failure message='boom'>boom</failure></testcase>"
            + "<testcase classname='demo.Alpha' name='a2' time='0.1'/>"
            + "<testcase classname='demo.Alpha' name='a3' time='0.1'/>"
            + "</testsuite>"
            + "<testsuite name='demo.Beta' tests='2' failures='0' errors='0' skipped='0'>"
            + "<testcase classname='demo.Beta' name='b1' time='0.1'/>"
            + "<testcase classname='demo.Beta' name='b2' time='0.1'/>"
            + "</testsuite>"
            + "</testsuites>";

    private static final String SECOND_BUILD = "<testsuites>"
            + "<testsuite name='demo.Alpha' tests='1' failures='0' errors='0' skipped='0'>"
            + "<testcase classname='demo.Alpha' name='a2' time='0.1'/>"
            + "</testsuite>"
            + "<testsuite name='demo.Beta' tests='3' failures='0' errors='0' skipped='1'>"
            + "<testcase classname='demo.Beta' name='b1' time='0.1'/>"
            + "<testcase classname='demo.Beta' name='b2' time='0.1'/>"
            + "<testcase classname='demo.Beta' name='b3' time='0.1'><skipped/></testcase>"
            + "</testsuite>"
            + "<testsuite name='demo.Gamma' tests='2' failures='1' errors='0' skipped='0'>"
            + "<testcase classname='demo.Gamma' name='g1' time='0.1'><failure message='boom'>boom</failure></testcase>"
            + "<testcase classname='demo.Gamma' name='g2' time='0.1'/>"
            + "</testsuite>"
            + "</testsuites>";

    @Issue("GH-1303")
    @Test
    void diffColumnsHoldTheNumericChangeSinceThePreviousBuild(JenkinsRule rule) throws Exception {
        FreeStyleProject project = rule.createFreeStyleProject();
        project.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                    throws InterruptedException, IOException {
                build.getWorkspace()
                        .child("TEST-demo.xml")
                        .write(build.getNumber() == 1 ? FIRST_BUILD : SECOND_BUILD, "UTF-8");
                return true;
            }
        });
        JUnitResultArchiver archiver = new JUnitResultArchiver("TEST-*.xml");
        archiver.setSkipPublishingChecks(true);
        project.getPublishersList().add(archiver);

        rule.assertBuildStatus(Result.UNSTABLE, project.scheduleBuild2(0).get());
        rule.assertBuildStatus(Result.UNSTABLE, project.scheduleBuild2(0).get());

        JenkinsRule.WebClient wc = WebClientFactory.createWebClientWithDisabledJavaScript(rule);
        HtmlPage page = wc.getPage(project.getBuildByNumber(2), "testReport/demo/");
        HtmlTable table = page.getHtmlElementById("testresult");

        List<String> headers = table.getHeader().getRows().get(0).getCells().stream()
                .map(HtmlTableCell::asNormalizedText)
                .toList();
        assertThat(
                headers,
                contains("Class", "Failed", "Diff", "Skipped", "Diff", "Passed", "Diff", "Total", "Diff", "Duration"));

        // fail, skip, pass and total diff of each class
        assertDiffs(row(table, "Alpha"), "-1", "0", "-1", "-2");
        assertDiffs(row(table, "Beta"), "0", "1", "0", "1");
        // a class without a previous result: the diff is its whole count
        assertDiffs(row(table, "Gamma"), "1", "0", "1", "2");
    }

    private static HtmlTableRow row(HtmlTable table, String name) {
        HtmlTableRow row = table.getBodies().get(0).getRows().stream()
                .filter(r -> r.getCell(0).asNormalizedText().equals(name))
                .findFirst()
                .orElse(null);
        assertNotNull(row, "no row for " + name);
        return row;
    }

    private static void assertDiffs(HtmlTableRow row, String fail, String skip, String pass, String total) {
        assertDiff(row.getCell(2), fail);
        assertDiff(row.getCell(4), skip);
        assertDiff(row.getCell(6), pass);
        assertDiff(row.getCell(8), total);
    }

    private static void assertDiff(HtmlTableCell cell, String expected) {
        assertEquals(expected, cell.getAttribute("data"), "data of " + cell);
        int value = Integer.parseInt(expected);
        String text = value == 0 ? "" : (value > 0 ? "+" : "") + value;
        assertEquals(text, cell.asNormalizedText(), "text of " + cell);
    }
}
