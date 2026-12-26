package hudson.tasks.junit;

import java.util.List;

public interface JUnitTask {
    String getTestResults();

    double getHealthScaleFactor();

    List<TestDataPublisher> getTestDataPublishers();

    String getStdioRetention();

    default StdioRetention getParsedStdioRetention() {
        return StdioRetention.parse(getStdioRetention());
    }

    @Deprecated
    boolean isKeepLongStdio();

    boolean isKeepProperties();

    boolean isKeepTestNames();

    boolean isAllowEmptyResults();

    default boolean isDisallowFileNotFound() {
        return false;
    }

    boolean isSkipPublishingChecks();

    String getChecksName();

    boolean isSkipOldReports();

    /**
     * Whether to archive the files attached to tests in Open Test Reporting reports as build artifacts.
     */
    default boolean isArchiveAttachments() {
        return false;
    }
}
