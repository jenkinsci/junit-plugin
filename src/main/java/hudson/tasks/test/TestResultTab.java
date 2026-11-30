package hudson.tasks.test;

import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Run;
import java.util.Collection;
import jenkins.management.Badge;
import jenkins.model.Tab;
import jenkins.model.TransientActionFactory;
import org.kohsuke.accmod.Restricted;
import org.kohsuke.accmod.restrictions.NoExternalUse;

/**
 * The tab of the new build page that shows the results of an {@link AbstractTestResultAction}.
 *
 * <p>
 * The new build page shows the transient tabs (and their widgets) first, in the order of the
 * {@link Extension#ordinal()} of their factories, and the tabs that are added to the run (like the
 * {@link AbstractTestResultAction}s) last. So the test results are shown as this transient tab instead, which
 * delegates to the action: the pages of the test results are still served by the action at its URL.
 */
@Restricted(NoExternalUse.class)
public final class TestResultTab extends Tab {
    private final AbstractTestResultAction<?> action;

    TestResultTab(Run<?, ?> run, AbstractTestResultAction<?> action) {
        super(run);
        this.action = action;
    }

    public AbstractTestResultAction<?> getAction() {
        return action;
    }

    @Override
    public String getIconFileName() {
        return action.getTabIconFileName();
    }

    @Override
    public String getDisplayName() {
        return action.getDisplayName();
    }

    @Override
    public String getUrlName() {
        return action.getUrlName();
    }

    @CheckForNull
    @Override
    public Badge getBadge() {
        return action.getBadge();
    }

    /**
     * Creates the tabs of the test results of a run. Shown before the tabs of other plugins with a lower ordinal,
     * e.g. coverage (-10) and warnings (-30), as in the build history.
     */
    @Extension(ordinal = 0)
    public static final class Factory extends TransientActionFactory<Run> {
        @Override
        public Class<Run> type() {
            return Run.class;
        }

        /** Required, as otherwise {@link #createFor(Run)} would call itself via {@link Run#getActions(Class)}. */
        @Override
        public Class<TestResultTab> actionType() {
            return TestResultTab.class;
        }

        @NonNull
        @Override
        public Collection<TestResultTab> createFor(@NonNull Run target) {
            Run<?, ?> run = target;
            // actions with an icon of their own are shown as a tab by themselves
            return run.getActions(AbstractTestResultAction.class).stream()
                    .filter(action -> action.getIconFileName() == null)
                    .map(action -> new TestResultTab(run, action))
                    .toList();
        }
    }
}
