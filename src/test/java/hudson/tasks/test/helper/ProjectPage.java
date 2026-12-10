package hudson.tasks.test.helper;

import java.io.IOException;
import org.htmlunit.html.HtmlPage;
import org.xml.sax.SAXException;

public class ProjectPage extends AbstractPage {

    public ProjectPage(HtmlPage projectPage) {
        super(projectPage);
    }

    // TODO can be removed after baseline is above https://github.com/jenkinsci/jenkins/pull/27447
    /**
     * Whether the page is rendered with the new job page UI (no side panel), on which the
     * "Latest Test Result" summary from {@code TestResultProjectAction/jobMain.jelly} is intentionally hidden.
     */
    public boolean isNewJobPage() {
        return htmlPage.getElementById("side-panel") == null;
    }

    /**
     * Asserts that the latest test report of the project has tests and can be opened.
     * On the old job page this goes through the "Latest Test Result" summary link;
     * on the new job page, where that summary is hidden, the report is opened by URL.
     */
    public TestResultsPage assertLatestTestReportHasTests() throws Exception {
        if (isNewJobPage()) {
            assertNoTestReportLink();
            return new TestResultsPage(htmlPage.getWebClient()
                    .getPage(htmlPage.getFullyQualifiedUrl(getHrefFromTestUrl(TEST_REPORT_URL))));
        }
        // TODO can be removed after baseline is above https://github.com/jenkinsci/jenkins/pull/27447
        return getLatestTestReportLink()
                .assertHasLatestTestResultText()
                .assertHasTests()
                .follow();
    }

    public LatestTestResultLink getLatestTestReportLink() throws IOException, SAXException {
        return new LatestTestResultLink(getTestReportAnchor(TEST_REPORT_URL));
    }

    public LatestTestResultLink getLatestAggregatedTestReportLink() throws IOException, SAXException {
        return new LatestTestResultLink(getTestReportAnchor(AGGREGATED_TEST_REPORT_URL));
    }

    @Override
    protected String getHrefFromTestUrl(String testUrl) {
        return "lastCompletedBuild/" + testUrl + "/";
    }

    public void assertNoTestReportLink() {
        assertNoLink(TEST_REPORT_URL);
    }

    public void assertNoAggregatedTestReportLink() {
        assertNoLink(AGGREGATED_TEST_REPORT_URL);
    }
}
