package hudson.tasks.junit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * Looking up the same test in another build ({@link CaseResult#getResultInRun}), as the test history page and
 * the claim plugin do, must find that test, and not a sibling, when a test name contains its class name or a
 * class name contains its package name.
 */
@WithJenkins
class FindCorrespondingResultTest {

    private static final String SHARED_SUITES = """
              <testsuite name="ui.BuildTest" tests="1">
                <testcase classname="ui.BuildTest" name="testRender"/>
              </testsuite>
              <testsuite name="ui.dTest" tests="1">
                <testcase classname="ui.dTest" name="testRender"/>
              </testsuite>
              <testsuite name="com.example.PlainTest" tests="1">
                <testcase classname="com.example.PlainTest" name="testSomething"/>
              </testsuite>
            """;

    private static final String FIRST_REPORT = "<testsuites>" + SHARED_SUITES + """
              <testsuite name="com.example.LoginTest" tests="2">
                <testcase classname="com.example.LoginTest" name="testLoginTestFailure"/>
                <testcase classname="com.example.LoginTest" name="ailure"/>
              </testsuite>
              <testsuite name="ui.QuidTest" tests="1">
                <testcase classname="ui.QuidTest" name="testRender"/>
              </testsuite>
            </testsuites>
            """;

    /** Like the first, plus tests that did not exist in the first build and whose names the old lookup cut down. */
    private static final String SECOND_REPORT = "<testsuites>" + SHARED_SUITES + """
              <testsuite name="com.example.LoginTest" tests="3">
                <testcase classname="com.example.LoginTest" name="testLoginTestFailure"/>
                <testcase classname="com.example.LoginTest" name="ailure"/>
                <testcase classname="com.example.LoginTest" name="testLoginTestXailure"/>
              </testsuite>
              <testsuite name="ui.QuidTest" tests="1">
                <testcase classname="ui.QuidTest" name="testRender"/>
              </testsuite>
              <testsuite name="ui.XuidTest" tests="1">
                <testcase classname="ui.XuidTest" name="testRender"/>
              </testsuite>
            </testsuites>
            """;

    @Test
    void sameTestIsFoundInPreviousBuild(JenkinsRule r) throws Exception {
        WorkflowJob job = r.createProject(WorkflowJob.class, "p");
        job.setDefinition(new CpsFlowDefinition(
                "node {\n"
                        + "  writeFile file: 'TEST-x.xml', text: currentBuild.number == 1 ? '''" + FIRST_REPORT
                        + "''' : '''" + SECOND_REPORT + "'''\n"
                        + "  junit 'TEST-x.xml'\n"
                        + "}",
                true));
        WorkflowRun first = r.buildAndAssertSuccess(job);
        WorkflowRun second = r.buildAndAssertSuccess(job);

        TestResult current = second.getAction(TestResultAction.class).getResult();
        TestResult previous = first.getAction(TestResultAction.class).getResult();

        assertCorresponds(current, previous, "com.example.LoginTest", "testLoginTestFailure");
        assertCorresponds(current, previous, "com.example.LoginTest", "ailure");
        assertCorresponds(current, previous, "ui.BuildTest", "testRender");
        assertCorresponds(current, previous, "ui.dTest", "testRender");
        assertCorresponds(current, previous, "ui.QuidTest", "testRender");
        assertCorresponds(current, previous, "com.example.PlainTest", "testSomething");

        ClassResult buildTest = current.byPackage("ui").getClassResult("BuildTest");
        assertSame(previous.byPackage("ui").getClassResult("BuildTest"), buildTest.getResultInRun(first));

        assertNull(
                find(current, "com.example.LoginTest", "testLoginTestXailure").getResultInRun(first));
        assertNull(find(current, "ui.XuidTest", "testRender").getResultInRun(first));
        assertNull(current.byPackage("ui").getClassResult("XuidTest").getResultInRun(first));
    }

    private static void assertCorresponds(TestResult current, TestResult previous, String className, String name) {
        CaseResult now = find(current, className, name);
        CaseResult before = find(previous, className, name);
        hudson.tasks.test.TestResult found = now.getResultInRun(before.getRun());
        assertSame(before, found, now.getId());
        assertEquals(className + "." + name, ((CaseResult) found).getFullName());
    }

    private static CaseResult find(TestResult result, String className, String name) {
        int dot = className.lastIndexOf('.');
        CaseResult found = result.byPackage(className.substring(0, dot))
                .getClassResult(className.substring(dot + 1))
                .getCaseResult(name);
        assertNotNull(found, className + "." + name);
        return found;
    }
}
