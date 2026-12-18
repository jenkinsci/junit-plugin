package hudson.tasks.test;

import edu.hm.hafner.echarts.Build;
import edu.hm.hafner.echarts.BuildResult;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.model.Run;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class TestResultActionIterable implements Iterable<BuildResult<AbstractTestResultAction<?>>> {
    private final AbstractTestResultAction<?> latestAction;
    private final Class<? extends AbstractTestResultAction> actionType;

    /**
     * Creates a new iterator that selects action of the given type {@code actionType}.
     *
     * @param baseline
     *         the baseline to start from
     */
    public TestResultActionIterable(final AbstractTestResultAction<?> baseline) {
        this(baseline, AbstractTestResultAction.class);
    }

    /**
     * Creates a new iterator that starts with the baseline and continues with the actions of the given type in the
     * previous builds.
     *
     * @param baseline
     *         the baseline to start from
     * @param actionType
     *         the type of the actions in the previous builds
     */
    @SuppressWarnings("rawtypes")
    TestResultActionIterable(
            final AbstractTestResultAction<?> baseline, final Class<? extends AbstractTestResultAction> actionType) {
        this.latestAction = baseline;
        this.actionType = actionType;
    }

    @NonNull
    @Override
    public Iterator<BuildResult<AbstractTestResultAction<?>>> iterator() {
        if (latestAction == null) {
            return new TestResultActionIterator(null, actionType);
        }
        return new TestResultActionIterator(latestAction, actionType);
    }

    private static class TestResultActionIterator implements Iterator<BuildResult<AbstractTestResultAction<?>>> {
        private AbstractTestResultAction<?> cursor;
        private AbstractTestResultAction<?> initialValue;
        private final Class<? extends AbstractTestResultAction> actionType;

        /**
         * Creates a new iterator starting from the baseline.
         *
         * @param baseline
         *         the run to start from
         * @param actionType
         *         the type of the actions in the previous builds
         */
        @SuppressWarnings("rawtypes")
        TestResultActionIterator(
                final AbstractTestResultAction<?> baseline,
                final Class<? extends AbstractTestResultAction> actionType) {
            initialValue = baseline;
            this.actionType = actionType;
        }

        @Override
        public boolean hasNext() {
            if (initialValue != null) {
                return true;
            }

            if (cursor == null) {
                return false;
            }

            AbstractTestResultAction<?> previousBuild = cursor.getPreviousResult(actionType, true);
            return previousBuild != null;
        }

        @Override
        public BuildResult<AbstractTestResultAction<?>> next() {
            if (initialValue == null && cursor == null) {
                throw new NoSuchElementException(
                        "There is no action available anymore. Use hasNext() before calling next().");
            }
            AbstractTestResultAction<?> buildAction = getBuildAction();
            if (buildAction != null) {
                cursor = buildAction;
                Run<?, ?> run = cursor.run;

                int buildTimeInSeconds = (int) (run.getTimeInMillis() / 1000);
                Build build = new Build(run.getNumber(), run.getDisplayName(), buildTimeInSeconds);
                return new BuildResult<>(build, buildAction);
            }

            throw new NoSuchElementException("No more runs with a test result available: " + cursor);
        }

        private AbstractTestResultAction<?> getBuildAction() {
            AbstractTestResultAction<?> run;
            if (initialValue != null) {
                run = initialValue;
                initialValue = null;
            } else {
                run = cursor.getPreviousResult(actionType, true);
            }
            return run;
        }
    }
}
