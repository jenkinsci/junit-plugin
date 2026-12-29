package hudson.tasks.junit;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import java.util.List;

public interface JUnitTask {
    String getTestResults();

    /** Optional Ant patterns for reports to omit from {@link #getTestResults()}. */
    @CheckForNull
    default String getExcludes() {
        return null;
    }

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
