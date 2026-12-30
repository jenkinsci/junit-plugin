package hudson.tasks.test;

import edu.hm.hafner.echarts.line.SeriesBuilder;
import java.util.HashMap;
import java.util.Map;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

@Restricted(NoExternalUse.class)
public class TestObjectTrendSeriesBuilder extends SeriesBuilder<TestObject> {

    @Override
    protected Map<String, Double> computeSeries(TestObject testObject) {
        Map<String, Double> series = new HashMap<>();

        double totalCount = testObject.getTotalCount();
        double failCount = testObject.getFailCount();
        double skipCount = testObject.getSkipCount();
        series.put(TestResultTrendSeriesBuilder.TOTALS_KEY, totalCount);
        series.put(TestResultTrendSeriesBuilder.PASSED_KEY, totalCount - failCount - skipCount);
        series.put(TestResultTrendSeriesBuilder.FAILED_KEY, failCount);
        series.put(TestResultTrendSeriesBuilder.SKIPPED_KEY, skipCount);
        return series;
    }
}
