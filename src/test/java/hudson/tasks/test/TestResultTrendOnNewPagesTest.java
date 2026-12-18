package hudson.tasks.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;

import hudson.FilePath;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.tasks.junit.JUnitResultArchiver;
import java.util.List;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.TouchBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * The trend of the test results is shown in the card of the test results on the new build page. If the new build page
 * is on, the new job page has no trend. Other job pages keep their trend chart.
 */
@WithJenkins
class TestResultTrendOnNewPagesTest {
    private static final String NEW_JOB_PAGE_FLAG = "new-job-page.flag.defaultValue";
    private static final String NEW_BUILD_PAGE_FLAG = "new-build-page.flag.defaultValue";

    private JenkinsRule j;
    private FreeStyleProject project;
    private FreeStyleBuild first;
    private FreeStyleBuild second;
    private FreeStyleBuild third;

    @BeforeEach
    void setUp(JenkinsRule rule) throws Exception {
        j = rule;
        project = j.createFreeStyleProject();
        project.getBuildersList().add(new TouchBuilder());
        project.getPublishersList().add(new JUnitResultArchiver("x.xml"));
        FilePath report = j.jenkins.getWorkspaceFor(project).child("x.xml");
        report.write("<testsuite><testcase classname='A' name='a'/></testsuite>", null);
        first = j.buildAndAssertSuccess(project);
        second = j.buildAndAssertSuccess(project);
        third = j.buildAndAssertSuccess(project);
    }

    @AfterEach
    void clearFlags() {
        System.clearProperty(NEW_JOB_PAGE_FLAG);
        System.clearProperty(NEW_BUILD_PAGE_FLAG);
    }

    @Test
    void newJobAndBuildPagesHaveNoTrendOnJobPage() throws Exception {
        System.setProperty(NEW_JOB_PAGE_FLAG, "true");
        System.setProperty(NEW_BUILD_PAGE_FLAG, "true");

        HtmlPage page = getPage(project.getUrl());

        assertThat(page.querySelectorAll(".echarts-trend"), empty());
        assertThat(legacyCards(page), empty());
    }

    @Test
    void newJobPageWithClassicBuildPageHasTrend() throws Exception {
        System.setProperty(NEW_JOB_PAGE_FLAG, "true");

        HtmlPage page = getPage(project.getUrl());

        assertThat(page.querySelectorAll(".echarts-trend"), hasSize(1));
    }

    @Test
    void classicJobPageHasTrend() throws Exception {
        HtmlPage page = getPage(project.getUrl());

        assertThat(page.querySelectorAll(".echarts-trend"), hasSize(1));
        assertThat(page.asNormalizedText(), containsString("Test Result Trend"));
    }

    @Test
    void buildCardShowsTrendOfTheBuild() throws Exception {
        System.setProperty(NEW_BUILD_PAGE_FLAG, "true");

        HtmlPage page = getPage(second.getUrl());

        DomNode card = testResultCard(page);
        DomNode chart = card.querySelector(".echarts-card-trend");
        assertThat(chart, notNullValue());
        assertThat(chart.getAttributes().getNamedItem("data-configuration-id").getNodeValue(), is("junit"));
        assertThat(
                chart.getAttributes().getNamedItem("data-build-url").getNodeValue(),
                is(j.contextPath + "/" + project.getUrl()));
        assertThat(chart.getAttributes().getNamedItem("data-url-name").getNodeValue(), is("testReport"));

        String model =
                second.getAction(AbstractTestResultAction.class).getTrendChart().getConfigurableBuildTrendModel("{}");
        assertThat(model, containsString("\"buildNumbers\":[1,2]"));
        assertThat(model, not(containsString("#3")));
    }

    @Test
    void buildCardOfFirstResultHasNoTrend() throws Exception {
        System.setProperty(NEW_BUILD_PAGE_FLAG, "true");

        HtmlPage page = getPage(first.getUrl());

        assertThat(testResultCard(page).querySelector(".echarts-card-trend"), is((DomNode) null));
        assertThat(
                third.getAction(AbstractTestResultAction.class).getTrendChart().isTrendVisible(), is(true));
    }

    @Test
    void buildCardSummarisesResultsOfOtherPlugins() throws Exception {
        System.setProperty(NEW_BUILD_PAGE_FLAG, "true");
        FreeStyleBuild build = j.buildAndAssertSuccess(j.createFreeStyleProject());
        build.addAction(new CustomTestResultAction());

        String text = testResultCard(getPage(build.getUrl())).getTextContent();

        assertThat(text, containsString("1 test failed"));
        assertThat(text, containsString("1 passed, 2 total"));
    }

    @Test
    void buildCardTrendUsesOnlyResultsOfTheSameType() throws Exception {
        FreeStyleProject other = j.createFreeStyleProject();
        FreeStyleBuild customOnly = j.buildAndAssertSuccess(other);
        customOnly.addAction(new CustomTestResultAction());
        FreeStyleBuild otherOnly = j.buildAndAssertSuccess(other);
        otherOnly.addAction(new OtherTestResultAction());
        FreeStyleBuild both = j.buildAndAssertSuccess(other);
        CustomTestResultAction custom = new CustomTestResultAction();
        both.addAction(custom);
        OtherTestResultAction otherAction = new OtherTestResultAction();
        both.addAction(otherAction);

        assertThat(
                custom.getTrendChart().getConfigurableBuildTrendModel("{}"), containsString("\"buildNumbers\":[1,3]"));
        assertThat(
                otherAction.getTrendChart().getConfigurableBuildTrendModel("{}"),
                containsString("\"buildNumbers\":[2,3]"));
    }

    private HtmlPage getPage(String url) throws Exception {
        try (JenkinsRule.WebClient wc = j.createWebClient().withJavaScriptEnabled(false)) {
            return wc.goTo(url);
        }
    }

    private static DomNode testResultCard(HtmlPage page) {
        return page.querySelectorAll(".jenkins-card").stream()
                .filter(card -> card.querySelector(".jenkins-card__title")
                        .getTextContent()
                        .strip()
                        .equals("Tests"))
                .findFirst()
                .orElseThrow();
    }

    /**
     * Returns the text of the Legacy cards that have content. Cores before 2.595 show the card even if it is empty.
     */
    private static List<String> legacyCards(HtmlPage page) {
        return page.querySelectorAll(".jenkins-card").stream()
                .filter(card -> card.querySelector(".jenkins-card__title")
                        .getTextContent()
                        .strip()
                        .equals("Legacy"))
                .map(card -> card.querySelector(".jenkins-card__content")
                        .getTextContent()
                        .strip())
                .filter(text -> !text.isEmpty())
                .toList();
    }

    private static final class CustomTestResultAction extends AbstractTestResultAction<CustomTestResultAction> {
        @Override
        public String getUrlName() {
            return "customReport";
        }

        @Override
        public int getFailCount() {
            return 1;
        }

        @Override
        public int getTotalCount() {
            return 2;
        }

        @Override
        public Object getResult() {
            return null;
        }
    }

    private static final class OtherTestResultAction extends AbstractTestResultAction<OtherTestResultAction> {
        @Override
        public String getUrlName() {
            return "otherReport";
        }

        @Override
        public int getFailCount() {
            return 0;
        }

        @Override
        public int getTotalCount() {
            return 3;
        }

        @Override
        public Object getResult() {
            return null;
        }
    }
}
