/*
 * The MIT License
 *
 * Copyright (c) 2004-2009, Sun Microsystems, Inc., Kohsuke Kawaguchi, Yahoo! Inc.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package hudson.tasks.junit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.collection.IsEmptyCollection.empty;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import hudson.FilePath;
import hudson.Functions;
import hudson.Launcher;
import hudson.XmlFile;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.tasks.Shell;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.htmlunit.AlertHandler;
import org.htmlunit.Page;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.xml.XmlPage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.Email;
import org.jvnet.hudson.test.Issue;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.TestBuilder;
import org.jvnet.hudson.test.TouchBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * @author Kohsuke Kawaguchi
 */
@WithJenkins
class CaseResultTest {
    //    /**
    //     * Verifies that Hudson can capture the stdout/stderr output from Maven surefire.
    //     */
    //    @Test
    //    void testSurefireOutput() throws Exception {
    //        setJavaNetCredential();
    //        configureDefaultMaven();
    //
    //        MavenModuleSet p = createMavenProject();
    //        p.setScm(new SubversionSCM(".../hudson/test-projects/junit-failure@16411"));
    //        MavenModuleSetBuild b = assertBuildStatus(UNSTABLE,p.scheduleBuild2(0).get());
    //        AbstractTestResultAction<?> t = b.getAction(AbstractTestResultAction.class);
    //        assertSame(1,t.getFailCount());
    //        CaseResult tc = t.getFailedTests().get(0);
    //        assertTrue(tc.getStderr().contains("stderr"));
    //        assertTrue(tc.getStdout().contains("stdout"));
    //    }

    private JenkinsRule rule;

    @BeforeEach
    void setUp(JenkinsRule rule) {
        this.rule = rule;
    }

    @Email("http://www.nabble.com/NPE-%28Fatal%3A-Null%29-in-recording-junit-test-results-td23562964.html")
    @Test
    void testIssue20090516() throws Exception {
        FreeStyleBuild b = configureTestBuild(null);
        TestResult tr = b.getAction(TestResultAction.class).getResult();
        assertEquals(3, tr.getFailedTests().size());
        // Alphabetic order to ensure a stable list regardless of parallel execution or multiple result suites.
        CaseResult cr = tr.getFailedTests().get(2);
        assertEquals("org.twia.vendor.VendorManagerTest", cr.getClassName());
        assertEquals("testGetVendorFirmKeyForVendorRep", cr.getName());

        // piggy back tests for annotate methods
        assertOutput(cr, "plain text", "plain text");
        assertOutput(
                cr,
                "line #1\nhttp://nowhere.net/\nline #2\n",
                "line #1\n" + "<a href=\"http://nowhere.net/\">http://nowhere.net/</a>\n" + "line #2\n");
        assertOutput(
                cr,
                "failed; see http://nowhere.net/",
                "failed; see <a href=\"http://nowhere.net/\">http://nowhere.net/</a>");
        assertOutput(
                cr,
                "failed (see http://nowhere.net/)",
                "failed (see <a href=\"http://nowhere.net/\">http://nowhere.net/</a>)");
        assertOutput(
                cr,
                "http://nowhere.net/ - failed: http://elsewhere.net/",
                "<a href=\"http://nowhere.net/\">http://nowhere.net/</a> - failed: <a href=\"http://elsewhere.net/\">http://elsewhere.net/</a>");
        assertOutput(cr, "https://nowhere.net/", "<a href=\"https://nowhere.net/\">https://nowhere.net/</a>");
        assertOutput(cr, "HTTPS://nowhere.net/", "<a href=\"HTTPS://nowhere.net/\">HTTPS://nowhere.net/</a>");
        assertOutput(cr, "stuffhttp://nowhere.net/", "stuffhttp://nowhere.net/");
        assertOutput(cr, "a < b && c < d", "a &lt; b &amp;&amp; c &lt; d");
        assertOutput(
                cr, "see <http://nowhere.net/>", "see &lt;<a href=\"http://nowhere.net/\">http://nowhere.net/</a>>");
        assertOutput(
                cr,
                "http://google.com/?q=stuff&lang=en",
                "<a href=\"http://google.com/?q&#61;stuff&amp;lang&#61;en\">http://google.com/?q&#61;stuff&amp;lang&#61;en</a>");
        assertOutput(
                cr,
                "http://localhost:8080/stuff/",
                "<a href=\"http://localhost:8080/stuff/\">http://localhost:8080/stuff/</a>");
        assertOutput(
                cr,
                "https://google.com\"onclick=alert(1)\"",
                "<a href=\"https://google.com\">https://google.com</a>\"onclick=alert(1)\"");
        assertOutput(
                cr,
                "see http://nowhere.net/docs.",
                "see <a href=\"http://nowhere.net/docs\">http://nowhere.net/docs</a>.");
        assertOutput(
                cr,
                "assert 'http://nowhere.net/api' == None",
                "assert '<a href=\"http://nowhere.net/api\">http://nowhere.net/api</a>' == None");
        assertOutput(
                cr,
                "http://nowhere.net/a, http://nowhere.net/b: refused",
                "<a href=\"http://nowhere.net/a\">http://nowhere.net/a</a>, <a href=\"http://nowhere.net/b\">http://nowhere.net/b</a>: refused");
    }

    /**
     * Verifies that malicious code is escaped when expanding a failed test on the summary page
     */
    @Test
    void noPopUpsWhenExpandingATest() throws Exception {
        assumeFalse(Functions.isWindows());

        FreeStyleProject project = rule.createFreeStyleProject("escape_test");

        // Shell command which includes a vulnerability
        Shell shell = new Shell("echo \"<?xml version=\\\"1.0\\\" encoding=\\\"UTF-8\\\" ?><testsuite "
                + "errors=\\\"1\\\" failures=\\\"0\\\" hostname=\\\"whocares\\\" "
                + "name=\\\"nobody\\\" tests=\\\"1\\\" time=\\\"0.016\\\" "
                + "timestamp=\\\"2023-01-01T15:42:30\\\"><testcase classname=\\\"'+alert(1)+'\\\""
                + " name=\\\"testHudsonReporting\\\" time=\\\"0.016\\\"><error type=\\\"java"
                + ".lang.NullPointerException\\\">java.lang.NullPointerException&#13;"
                + "</error></testcase></testsuite>\" > junit.xml");

        // Schedule a build of the project, passing in the shell command
        project.getBuildersList().add(shell);
        project.getPublishersList().add(new JUnitResultArchiver("*.xml"));
        FreeStyleBuild build = project.scheduleBuild2(1).get();
        rule.assertBuildStatus(Result.UNSTABLE, build);
        TestResult testResult = build.getAction(TestResultAction.class).getResult();

        //  Mock an HTML page and create a new alerter to track if there are any popups
        JenkinsRule.WebClient webClient = rule.createWebClient();
        Alerter alerter = new Alerter();
        webClient.setAlertHandler(alerter);
        HtmlPage page = webClient.goTo("job/escape_test/1/testReport/");

        // The Xpath here is for the '+' on the page, which when clicked expands the test
        // the element we want to test is the first icon-sm in the list from the page
        List<HtmlElement> elements = page.getByXPath("//*[@class='icon-sm']");
        elements.get(0).click();
        webClient.waitForBackgroundJavaScript(2000);
        assertThat(alerter.messages, empty());
    }

    static class Alerter implements AlertHandler {
        List<String> messages = Collections.synchronizedList(new ArrayList<>());

        @Override
        public void handleAlert(final Page page, final String message) {
            messages.add(message);
        }
    }

    /**
     * Verifies that the error message and stacktrace from a failed junit test actually render properly.
     */
    @Issue("JENKINS-4257")
    @Test
    void testFreestyleErrorMsgAndStacktraceRender() throws Exception {
        FreeStyleBuild b = configureTestBuild("render-test");
        TestResult tr = b.getAction(TestResultAction.class).getResult();
        assertEquals(3, tr.getFailedTests().size());
        CaseResult cr = tr.getFailedTests().get(1);
        assertEquals("org.twia.vendor.VendorManagerTest", cr.getClassName());
        assertEquals("testGetRevokedClaimsForAdjustingFirm", cr.getName());
        assertNotNull(cr.getErrorDetails(), "Error details should not be null");
        assertNotNull(cr.getErrorStackTrace(), "Error stacktrace should not be null");

        String testUrl = cr.getRelativePathFrom(tr);

        HtmlPage page = rule.createWebClient().goTo("job/render-test/1/testReport/" + testUrl);

        HtmlElement errorMsg =
                (HtmlElement) page.getByXPath("//summary[normalize-space(.)='Error Details']/following-sibling::*")
                        .get(0);

        assertEquals(cr.annotate(cr.getErrorDetails()).replaceAll("&lt;", "<"), errorMsg.getTextContent());
        HtmlElement errorStackTrace =
                (HtmlElement) page.getByXPath("//summary[normalize-space(.)='Stack Trace']/following-sibling::*")
                        .get(0);
        // Have to do some annoying replacing here to get the same text Jelly produces in the end.
        assertEquals(
                cr.annotate(cr.getErrorStackTrace()).replaceAll("&lt;", "<").replace("\r\n", "\n"),
                errorStackTrace.getTextContent());

        // Only Java stack traces get stack trace highlighting
        assertEquals("", ((HtmlElement) errorMsg.getFirstByXPath(".//code")).getAttribute("class"));
        assertEquals(
                "language-javastacktrace",
                ((HtmlElement) errorStackTrace.getFirstByXPath(".//code")).getAttribute("class"));
    }

    @Issue("https://github.com/jenkinsci/junit-plugin/issues/1296")
    @Test
    void urlsInTestOutputAreRenderedAsLinks() throws Exception {
        String report = "<testsuite name='url-demo' tests='2' failures='1' skipped='1'>"
                + "<testcase classname='demo' name='failing'>"
                + "<failure message='failed, see https://example.com/message'>java.lang.AssertionError: see https://example.com/trace\n"
                + "\tat demo.T.t(T.java:1)</failure>"
                + "<system-out>see https://example.com/plain for details &lt;b&gt;bold&lt;/b&gt; &lt;img src=x onerror=alert(1)&gt;</system-out>"
                + "<system-err>err http://example.com/err?a=1&amp;b=2</system-err>"
                + "</testcase>"
                + "<testcase classname='demo' name='skipped'><skipped message='tracked in https://example.com/skip'/></testcase>"
                + "</testsuite>";
        FreeStyleProject p = rule.createFreeStyleProject("urls");
        p.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                    throws InterruptedException, IOException {
                build.getWorkspace().child("junit.xml").write(report, "UTF-8");
                return true;
            }
        });
        p.getPublishersList().add(new JUnitResultArchiver("*.xml"));
        rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0).get());

        JenkinsRule.WebClient wc = rule.createWebClient();
        HtmlPage failing = wc.goTo("job/urls/1/testReport/(root)/demo/failing/");
        assertLink(failing, "Error Details", "https://example.com/message");
        assertLink(failing, "Stack Trace", "https://example.com/trace");
        assertLink(failing, "Standard Output", "https://example.com/plain");
        assertLink(failing, "Standard Error", "http://example.com/err?a=1&b=2");
        // everything except the links stays escaped text
        HtmlElement stdout = outputCode(failing, "Standard Output");
        assertTrue(stdout.getElementsByTagName("b").isEmpty());
        assertTrue(stdout.getElementsByTagName("img").isEmpty());
        assertTrue(stdout.getTextContent().contains("<b>bold</b> <img src=x onerror=alert(1)>"));
        // the copy button copies the raw text, not the generated HTML
        HtmlElement copy = failing.getFirstByXPath(
                "//summary[contains(normalize-space(.),'Standard Output')]//button[contains(@class,'jenkins-copy-button')]");
        assertEquals(
                "see https://example.com/plain for details <b>bold</b> <img src=x onerror=alert(1)>",
                copy.getAttribute("text"));

        assertLink(wc.goTo("job/urls/1/testReport/(root)/demo/skipped/"), "Skip Message", "https://example.com/skip");

        // the expandable summary on the test report pages uses the same template
        // (served as text/plain and inserted into the page by failureSummary.js)
        String summary = wc.goTo("job/urls/1/testReport/(root)/demo/failing/summary", "text/plain")
                .getWebResponse()
                .getContentAsString();
        assertThat(summary, containsString("<a href=\"https://example.com/plain\">https://example.com/plain</a>"));
        assertThat(summary, containsString("<a href=\"https://example.com/trace\">https://example.com/trace</a>"));
        assertThat(summary, not(containsString("<img")));
    }

    private static HtmlElement outputCode(HtmlPage page, String title) {
        HtmlElement code =
                page.getFirstByXPath("//summary[normalize-space(.)='" + title + "']/following-sibling::pre/code");
        assertNotNull(code, title);
        return code;
    }

    @Issue("https://github.com/jenkinsci/junit-plugin/issues/718")
    @Test
    void displaysTypeWhenReportedForSkippedTest() throws Exception {
        String report = """
                <testsuite name="example" tests="2" skipped="2">
                  <testcase classname="demo" name="expectedFailure">
                    <skipped type="pytest.xfail" message="known bug"/>
                  </testcase>
                  <testcase classname="demo" name="regularSkip">
                    <skipped message="unsupported environment"/>
                  </testcase>
                </testsuite>
                """;
        FreeStyleProject project = rule.createFreeStyleProject("skipped-tests");
        project.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                    throws InterruptedException, IOException {
                build.getWorkspace().child("junit.xml").write(report, "UTF-8");
                return true;
            }
        });
        project.getPublishersList().add(new JUnitResultArchiver("junit.xml"));
        FreeStyleBuild build = rule.buildAndAssertSuccess(project);

        TestResult reloaded = new TestResult();
        reloaded.parse(new XmlFile(TestResultAction.XSTREAM, new File(build.getRootDir(), "junitResult.xml")));
        CaseResult reloadedCase =
                reloaded.getSuites().iterator().next().getCases().get(0);
        assertEquals("pytest.xfail", reloadedCase.getSkippedType());

        try (JenkinsRule.WebClient webClient = rule.createWebClient()) {
            HtmlPage expectedFailure = webClient.goTo("job/skipped-tests/1/testReport/(root)/demo/expectedFailure/");
            assertEquals(
                    "known bug", outputCode(expectedFailure, "Skip Message").getTextContent());
            assertEquals(
                    "pytest.xfail", outputCode(expectedFailure, "Skip Type").getTextContent());

            HtmlPage regularSkip = webClient.goTo("job/skipped-tests/1/testReport/(root)/demo/regularSkip/");
            assertEquals(
                    "unsupported environment",
                    outputCode(regularSkip, "Skip Message").getTextContent());
            assertTrue(regularSkip
                    .getByXPath("//summary[normalize-space(.)='Skip Type']")
                    .isEmpty());
        }
    }

    private static void assertLink(HtmlPage page, String title, String url) {
        List<HtmlElement> links = outputCode(page, title).getElementsByTagName("a");
        assertEquals(1, links.size(), title);
        assertEquals(url, links.get(0).getAttribute("href"));
        assertEquals(url, links.get(0).getTextContent());
    }

    @Test
    void copyAsPromptButtonIsShownForFailuresOnly() throws Exception {
        FreeStyleBuild b = configureTestBuild("copy-as-prompt");
        TestResult tr = b.getAction(TestResultAction.class).getResult();

        CaseResult failed = tr.getFailedTests().get(1);
        HtmlPage failedPage =
                rule.createWebClient().goTo("job/copy-as-prompt/1/testReport/" + failed.getRelativePathFrom(tr));

        HtmlElement copyButton = failedPage.getFirstByXPath(
                "//button[contains(@class,'jenkins-copy-button') and normalize-space(.)='Copy as prompt']");
        assertNotNull(copyButton);

        String prompt = copyButton.getAttribute("text");
        assertFalse(prompt.isEmpty());
        assertTrue(prompt.contains("Test: " + failed.getDisplayName()));
        assertTrue(prompt.contains("Class: " + failed.getClassName()));
        assertTrue(prompt.contains("Build: " + b.getFullDisplayName()));
        assertTrue(prompt.contains("Error details:\n" + failed.getErrorDetails()));
        assertTrue(prompt.contains("\nStack trace:\n"));
        assertTrue(prompt.endsWith("Page URL: " + failedPage.getUrl().toExternalForm() + "\n"));

        CaseResult passed = tr.getPassedTests().get(0);
        HtmlPage passedPage =
                rule.createWebClient().goTo("job/copy-as-prompt/1/testReport/" + passed.getRelativePathFrom(tr));
        assertTrue(passedPage
                .getByXPath("//button[normalize-space(.)='Copy as prompt']")
                .isEmpty());
    }

    /**
     * Verify fields show up at the correct visibility in the remote API
     */
    private static final String[] MAX_VISIBILITY_FIELDS = {"name"};

    private static final String[] REDUCED_VISIBILITY_FIELDS = {"stdout", "stderr", "errorStackTrace", "errorDetails"};
    private static final String[] OTHER_FIELDS = {"duration", "className", "failedSince", "age", "skipped", "status"};

    @Email(
            "http://jenkins.361315.n4.nabble.com/Change-remote-API-visibility-for-CaseResult-getStdout-getStderr-td395102.html")
    @Test
    void testRemoteApiDefaultVisibility() throws Exception {
        FreeStyleBuild b = configureTestBuild("test-remoteapi");

        XmlPage page = (XmlPage) rule.createWebClient()
                .goTo(
                        "job/test-remoteapi/1/testReport/org.twia.vendor/VendorManagerTest/testCreateAdjustingFirm/api/xml",
                        "application/xml");

        int found;

        found = page.getByXPath(composeXPath(MAX_VISIBILITY_FIELDS)).size();
        assertTrue(found > 0, "Should have found an element, but found " + found);

        found = page.getByXPath(composeXPath(REDUCED_VISIBILITY_FIELDS)).size();
        assertTrue(found > 0, "Should have found an element, but found " + found);

        found = page.getByXPath(composeXPath(OTHER_FIELDS)).size();
        assertTrue(found > 0, "Should have found an element, but found " + found);
    }

    @Email(
            "http://jenkins.361315.n4.nabble.com/Change-remote-API-visibility-for-CaseResult-getStdout-getStderr-td395102.html")
    @Test
    void testRemoteApiNoDetails() throws Exception {
        FreeStyleBuild b = configureTestBuild("test-remoteapi");

        XmlPage page = (XmlPage) rule.createWebClient()
                .goTo(
                        "job/test-remoteapi/1/testReport/org.twia.vendor/VendorManagerTest/testCreateAdjustingFirm/api/xml?depth=-1",
                        "application/xml");

        int found;

        found = page.getByXPath(composeXPath(MAX_VISIBILITY_FIELDS)).size();
        assertTrue(found > 0, "Should have found an element, but found " + found);

        found = page.getByXPath(composeXPath(REDUCED_VISIBILITY_FIELDS)).size();
        assertEquals(0, found, "Should have found 0 elements, but found " + found);

        found = page.getByXPath(composeXPath(OTHER_FIELDS)).size();
        assertTrue(found > 0, "Should have found an element, but found " + found);
    }

    @Email(
            "http://jenkins.361315.n4.nabble.com/Change-remote-API-visibility-for-CaseResult-getStdout-getStderr-td395102.html")
    @Test
    void testRemoteApiNameOnly() throws Exception {
        FreeStyleBuild b = configureTestBuild("test-remoteapi");

        XmlPage page = (XmlPage) rule.createWebClient()
                .goTo(
                        "job/test-remoteapi/1/testReport/org.twia.vendor/VendorManagerTest/testCreateAdjustingFirm/api/xml?depth=-10",
                        "application/xml");

        int found;

        found = page.getByXPath(composeXPath(MAX_VISIBILITY_FIELDS)).size();
        assertTrue(found > 0, "Should have found an element, but found " + found);

        found = page.getByXPath(composeXPath(REDUCED_VISIBILITY_FIELDS)).size();
        assertEquals(0, found, "Should have found 0 elements, but found " + found);

        found = page.getByXPath(composeXPath(OTHER_FIELDS)).size();
        assertEquals(0, found, "Should have found 0 elements, but found " + found);
    }

    /**
     * Makes sure the summary page remains text/plain (see commit 7089a81 in JENKINS-1544) but
     * the index page must be in text/html.
     */
    @Issue("JENKINS-21261")
    @Test
    void testContentType() throws Exception {
        configureTestBuild("foo");
        JenkinsRule.WebClient wc = rule.createWebClient();
        wc.goTo("job/foo/1/testReport/org.twia.vendor/VendorManagerTest/testCreateAdjustingFirm/", "text/html");

        wc.goTo("job/foo/1/testReport/org.twia.vendor/VendorManagerTest/testCreateAdjustingFirm/summary", "text/plain");
    }

    /**
     * Execute twice a failing test and make sure its failing age is 2
     */
    @Issue("JENKINS-30413")
    @Test
    void testAge() throws Exception {
        String projectName = "tr-age-test";
        String testResultResourceFile = "JENKINS-30413.xml";

        // Create a job:
        FreeStyleProject p = rule.createFreeStyleProject(projectName);
        p.getPublishersList().add(new JUnitResultArchiver("*.xml"));
        // add builder copying test result file
        p.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                    throws InterruptedException, IOException {
                FilePath junitFile = build.getWorkspace().child("junit.xml");
                junitFile.copyFrom(getClass().getResource(testResultResourceFile));
                // sadly this can be flaky for 1ms.... (but hey changing to nano even in core might complicated :))
                junitFile.touch(System.currentTimeMillis() + 1L);
                return true;
            }
        });

        // First build execution
        {
            FreeStyleBuild b1 =
                    rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0).get());

            // First build result analysis:
            TestResult tr = b1.getAction(TestResultAction.class).getResult();
            assertEquals(1, tr.getFailedTests().size());
            CaseResult cr = tr.getFailedTests().get(0);
            assertEquals(1, cr.getAge()); // First execution, failing test age is expected to be 1
        }

        // Second build execution
        {
            FreeStyleBuild b2 =
                    rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0).get());

            // Second build result analysis:
            TestResult tr2 = b2.getAction(TestResultAction.class).getResult();
            assertEquals(1, tr2.getFailedTests().size());
            CaseResult cr2 = tr2.getFailedTests().get(0);
            assertEquals(2, cr2.getAge()); // At second execution, failing test age should be 2
        }
    }

    @Test
    void testRegressionAndFixedCounts() throws Exception {
        FreeStyleProject p = rule.createFreeStyleProject();
        p.getBuildersList().add(new TouchBuilder());
        p.getPublishersList().add(new JUnitResultArchiver("x.xml"));
        FilePath report = rule.jenkins.getWorkspaceFor(p).child("x.xml");

        report.write(
                "<testsuite>"
                        + "<testcase classname='A' name='fixed'><failure/></testcase>"
                        + "<testcase classname='A' name='regressed'/>"
                        + "<testcase classname='A' name='stillFailing'><failure/></testcase>"
                        + "</testsuite>",
                null);
        TestResult tr1 = rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0))
                .getAction(TestResultAction.class)
                .getResult();
        assertEquals(0, tr1.getRegressionCount());
        assertEquals(0, tr1.getFixedCount());

        report.write(
                "<testsuite>"
                        + "<testcase classname='A' name='fixed'/>"
                        + "<testcase classname='A' name='regressed'><failure/></testcase>"
                        + "<testcase classname='A' name='stillFailing'><failure/></testcase>"
                        + "</testsuite>",
                null);
        TestResult tr2 = rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0))
                .getAction(TestResultAction.class)
                .getResult();
        assertEquals(1, tr2.getRegressionCount());
        assertEquals(1, tr2.getFixedCount());
    }

    private FreeStyleBuild configureTestBuild(String projectName) throws Exception {
        FreeStyleProject p =
                projectName == null ? rule.createFreeStyleProject() : rule.createFreeStyleProject(projectName);
        p.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                    throws InterruptedException, IOException {
                build.getWorkspace().child("junit.xml").copyFrom(getClass().getResource("junit-report-20090516.xml"));
                return true;
            }
        });
        p.getBuildersList().add(new TouchBuilder());
        p.getPublishersList().add(new JUnitResultArchiver("*.xml"));
        return rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0).get());
    }

    @Test
    void emptyName() throws Exception {
        FreeStyleProject p = rule.createFreeStyleProject();
        rule.jenkins
                .getWorkspaceFor(p)
                .child("x.xml")
                .write("<testsuite><testcase classname=''></testcase></testsuite>", null);
        p.getBuildersList().add(new TouchBuilder());
        p.getPublishersList().add(new JUnitResultArchiver("x.xml"));
        rule.buildAndAssertSuccess(p);
    }

    @Test
    void testProperties() throws Exception {
        String projectName = "properties-test";
        String testResultResourceFile = "junit-report-with-properties.xml";

        FreeStyleProject p = rule.createFreeStyleProject(projectName);
        p.getPublishersList().add(new JUnitResultArchiver("*.xml", false, true, null, 1.0));
        p.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                    throws InterruptedException, IOException {
                FilePath junitFile = build.getWorkspace().child("junit.xml");
                junitFile.copyFrom(getClass().getResource(testResultResourceFile));
                // sadly this can be flaky for 1ms.... (but hey changing to nano even in core might complicated :))
                junitFile.touch(System.currentTimeMillis() + 1L);
                return true;
            }
        });
        FreeStyleBuild b =
                rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0).get());

        TestResult tr = b.getAction(TestResultAction.class).getResult();

        assertEquals(1, tr.getSuites().size());

        SuiteResult sr = tr.getSuite("io.jenkins.example.with.properties");
        Map<String, String> props = sr.getProperties();
        assertEquals("value1", props.get("prop1"));
        String[] lines = props.get("multiline").split("\n");
        assertEquals("", lines[0]);
        assertEquals("          Config line 1", lines[1]);
        assertEquals("          Config line 2", lines[2]);
        assertEquals("          Config line 3", lines[3]);

        assertEquals(2, sr.getCases().size());
        CaseResult cr;
        cr = sr.getCase("io.jenkins.example.with.properties.testCaseA");
        assertEquals("description of test testCaseA", cr.getProperties().get("description"));
        cr = sr.getCase("io.jenkins.example.with.properties.testCaseZ");
        assertEquals(0, cr.getProperties().size());
    }

    @Test
    void testDontKeepProperties() throws Exception {
        String projectName = "properties-test";
        String testResultResourceFile = "junit-report-with-properties.xml";

        FreeStyleProject p = rule.createFreeStyleProject(projectName);
        p.getPublishersList().add(new JUnitResultArchiver("*.xml", false, false, null, 1.0));
        p.getBuildersList().add(new TestBuilder() {
            @Override
            public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                    throws InterruptedException, IOException {
                FilePath junitFile = build.getWorkspace().child("junit.xml");
                junitFile.copyFrom(getClass().getResource(testResultResourceFile));
                // sadly this can be flaky for 1ms.... (but hey changing to nano even in core might complicated :))
                junitFile.touch(System.currentTimeMillis() + 1L);
                return true;
            }
        });
        FreeStyleBuild b =
                rule.assertBuildStatus(Result.UNSTABLE, p.scheduleBuild2(0).get());

        TestResult tr = b.getAction(TestResultAction.class).getResult();

        assertEquals(1, tr.getSuites().size());

        SuiteResult sr = tr.getSuite("io.jenkins.example.with.properties");
        Map<String, String> props = sr.getProperties();
        assertEquals(0, props.size());

        CaseResult cr;
        cr = sr.getCase("io.jenkins.example.with.properties.testCaseA");
        assertEquals(0, cr.getProperties().size());
        cr = sr.getCase("io.jenkins.example.with.properties.testCaseZ");
        assertEquals(0, cr.getProperties().size());
    }

    /**
     * Test truncation works along unicode codepoint boundaries.
     */
    @Test
    void testCleanupTruncated() throws Exception {
        // empty
        assertEquals("", CaseResult.cleanupTruncated("").toString());
        // ordinary
        assertEquals("abc", CaseResult.cleanupTruncated("abc").toString());
        // starts with a trail surrogate.
        assertEquals("abc", CaseResult.cleanupTruncated("\uDC00abc").toString());
        // ends with a lead surrogate.
        assertEquals("abc", CaseResult.cleanupTruncated("abc\uD800").toString());
        // starts with trail surrogate and ends with lead surrogate
        assertEquals("abc", CaseResult.cleanupTruncated("\uDC00abc\uD800").toString());
    }

    private String composeXPath(String[] fields) {
        StringBuilder tmp = new StringBuilder(100);
        for (String f : fields) {
            if (!tmp.isEmpty()) {
                tmp.append("|");
            }
            tmp.append("//caseResult/");
            tmp.append(f);
        }

        return tmp.toString();
    }

    private void assertOutput(CaseResult cr, String in, String out) {
        assertEquals(out, cr.annotate(in));
    }
}
