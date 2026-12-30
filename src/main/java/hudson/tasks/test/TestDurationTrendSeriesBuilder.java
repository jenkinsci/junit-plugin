package hudson.tasks.test;

import edu.hm.hafner.echarts.line.SeriesBuilder;
import java.util.HashMap;
import java.util.Map;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

@Restricted(NoExternalUse.class)
public class TestDurationTrendSeriesBuilder extends SeriesBuilder<TestObject> {
    public static final String SECONDS = "Seconds";

    @Override
    protected Map<String, Double> computeSeries(TestObject testObject) {
        Map<String, Double> series = new HashMap<>();

        series.put(SECONDS, Math.floor(testObject.getDuration()));
        series.put("failed", (double) testObject.getFailCount());
        series.put("skipped", (double) testObject.getSkipCount());
        series.put("passed", (double) testObject.getPassCount());

        return series;
    }
}
