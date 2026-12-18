package hudson.tasks.test.helper;

import java.io.IOException;
import org.htmlunit.html.HtmlPage;
import org.xml.sax.SAXException;

public class BuildPage extends AbstractPage {

    public BuildPage(HtmlPage htmlPage) {
        super(htmlPage);
    }

    @Override
    protected String getHrefFromTestUrl(String testUrl) {
        return testUrl + "/";
    }

    public boolean isNewBuildPage() {
        return htmlPage.getElementById("side-panel") == null;
    }

    public TestResultsPage assertTestReportHasTests() throws Exception {
        if (isNewBuildPage()) {
            return followCard(TEST_REPORT_URL);
        }
        return getTestReportLink().assertHasTestResultText().assertHasTests().follow();
    }

    public TestResultsPage assertAggregatedTestReportHasTests() throws Exception {
        if (isNewBuildPage()) {
            return followCard(AGGREGATED_TEST_REPORT_URL);
        }
        return getAggregatedTestReportLink()
                .assertHasAggregatedTestResultText()
                .assertHasTests()
                .follow();
    }

    public TestResultsPage assertAggregatedTestReportHasNoTests() throws Exception {
        if (isNewBuildPage()) {
            return followCard(AGGREGATED_TEST_REPORT_URL);
        }
        return getAggregatedTestReportLink()
                .assertHasAggregatedTestResultText()
                .assertNoTests()
                .follow();
    }

    private TestResultsPage followCard(String testUrl) throws Exception {
        return new TestResultsPage((HtmlPage) htmlPage.getAnchorByHref(testUrl).openLinkInNewWindow());
    }

    public TestResultLink getAggregatedTestReportLink() throws IOException, SAXException {
        return new TestResultLink(getTestReportAnchor(AGGREGATED_TEST_REPORT_URL));
    }

    public TestResultLink getTestReportLink() throws IOException, SAXException {
        return new TestResultLink(getTestReportAnchor(TEST_REPORT_URL));
    }

    public void assertNoTestReportLink() {
        assertNoLink(TEST_REPORT_URL);
    }

    public void assertNoAggregatedTestReportLink() {
        assertNoLink(AGGREGATED_TEST_REPORT_URL);
    }
}
