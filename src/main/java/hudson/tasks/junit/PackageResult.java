/*
 * The MIT License
 *
 * Copyright (c) 2004-2009, Sun Microsystems, Inc., Kohsuke Kawaguchi, Daniel Dyer, id:cactusman, Tom Huybrechts, Yahoo!, Inc.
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

import hudson.model.Run;
import hudson.tasks.test.MetaTabulatedResult;
import hudson.tasks.test.TestResult;
import io.jenkins.plugins.junit.storage.TestResultImpl;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.kohsuke.stapler.StaplerRequest2;
import org.kohsuke.stapler.StaplerResponse2;
import org.kohsuke.stapler.export.Exported;

/**
 * Cumulative test result for a package.
 *
 * @author Kohsuke Kawaguchi
 */
public final class PackageResult extends MetaTabulatedResult implements Comparable<PackageResult> {

    private final String packageName;
    private transient String safeName;
    /**
     * All {@link ClassResult}s keyed by their short name.
     */
    private final Map<String, ClassResult> classes = new TreeMap<>();

    private int passCount, failCount, skipCount;
    private final hudson.tasks.junit.TestResult parent;
    private float duration;
    private long startTime;

    public PackageResult(hudson.tasks.junit.TestResult parent, String packageName) {
        this.packageName = packageName;
        this.parent = parent;
        this.startTime = -1;
    }

    @Override
    public Run<?, ?> getRun() {
        return parent == null ? null : parent.getRun();
    }

    @Override
    public hudson.tasks.junit.TestResult getParent() {
        return parent;
    }

    @Exported(visibility = 999)
    @Override
    public String getName() {
        return packageName;
    }

    @Override
    public synchronized String getSafeName() {
        if (safeName != null) {
            return safeName;
        }
        Collection<PackageResult> siblings = parent == null ? Collections.emptyList() : parent.getChildren();
        return safeName = uniquifyName(siblings, safe(getName()));
    }

    @Override
    public TestResult findCorrespondingResult(String id) {
        if (id == null) {
            return null;
        }
        TestResult direct = findChildResult(id);
        if (direct != null) {
            return direct;
        }

        String myID = safe(getName());
        if (!myID.isEmpty()) {
            int base = id.indexOf(myID);
            while (base >= 0) {
                int after = base + myID.length();
                boolean startOk = base == 0 || isIdSeparator(id.charAt(base - 1));
                boolean endOk = after + 1 < id.length() && isIdSeparator(id.charAt(after));
                if (startOk && endOk) {
                    TestResult match = findChildResult(id.substring(after + 1));
                    if (match != null) {
                        return match;
                    }
                }
                base = id.indexOf(myID, base + 1);
            }
        }

        return null;
    }

    private TestResult findChildResult(String path) {
        String className = path;
        String subId = null;
        int classNameEnd = path.indexOf('/');
        if (classNameEnd > 0) {
            subId = path.substring(classNameEnd + 1);
            if (subId.isEmpty()) {
                subId = null;
            }
            className = path.substring(0, classNameEnd);
        }

        ClassResult child = getClassResult(className);
        if (child != null && subId != null) {
            return child.findCorrespondingResult(subId);
        }

        return child;
    }

    private static boolean isIdSeparator(char c) {
        return c == '/' || c == '.';
    }

    @Override
    public String getTitle() {
        return Messages.PackageResult_getTitle(getDisplayName());
    }

    @Override
    public String getChildTitle() {
        return Messages.PackageResult_getChildTitle();
    }

    @Override
    public String getChildType() {
        return "class";
    }

    // TODO: wait until stapler 1.60 to do this @Exported
    @Override
    public float getDuration() {
        return duration;
    }

    public long getStartTime() {
        return startTime;
    }

    @Exported
    @Override
    public int getPassCount() {
        return passCount;
    }

    @Exported
    @Override
    public int getFailCount() {
        return failCount;
    }

    @Exported
    @Override
    public int getSkipCount() {
        return skipCount;
    }

    @Override
    public Object getDynamic(String name, StaplerRequest2 req, StaplerResponse2 rsp) {
        ClassResult result = getClassResult(name);
        if (result != null) {
            return result;
        } else {
            return super.getDynamic(name, req, rsp);
        }
    }

    public ClassResult getClassResult(String name) {
        return classes.get(name);
    }

    @Exported(name = "child")
    @Override
    public Collection<ClassResult> getChildren() {
        return classes.values();
    }

    /**
     * Whether this test result has children.
     */
    @Override
    public boolean hasChildren() {
        int totalTests = passCount + failCount + skipCount;
        return totalTests != 0;
    }

    /**
     * Returns a list of the failed cases, in no particular
     * sort order
     */
    @Override
    public List<CaseResult> getFailedTests() {
        TestResultImpl pluggableStorage = parent.getPluggableStorage();
        if (pluggableStorage != null) {
            return pluggableStorage.getFailedTestsByPackage(packageName);
        }

        List<CaseResult> r = new ArrayList<>();
        for (ClassResult clr : classes.values()) {
            for (CaseResult cr : clr.getChildren()) {
                if (cr.isFailed()) {
                    r.add(cr);
                }
            }
        }
        return r;
    }

    /**
     * Returns a list of the failed cases, sorted by age.
     *
     * @return a list of the failed cases, sorted by age.
     */
    public List<CaseResult> getFailedTestsSortedByAge() {
        List<CaseResult> failedTests = getFailedTests();
        failedTests.sort(CaseResult.BY_AGE);
        return failedTests;
    }

    /**
     * Gets the "children" of this test result that passed
     *
     * @return the children of this test result, if any, or an empty collection
     */
    @Override
    public List<CaseResult> getPassedTests() {
        TestResultImpl pluggableStorage = parent.getPluggableStorage();
        if (pluggableStorage != null) {
            return pluggableStorage.getPassedTestsByPackage(packageName);
        }

        List<CaseResult> r = new ArrayList<>();
        for (ClassResult clr : classes.values()) {
            for (CaseResult cr : clr.getChildren()) {
                if (cr.isPassed()) {
                    r.add(cr);
                }
            }
        }
        r.sort(CaseResult.BY_AGE);
        return r;
    }

    /**
     * Gets the "children" of this test result that were skipped
     *
     * @return the children of this test result, if any, or an empty list
     */
    @Override
    public List<CaseResult> getSkippedTests() {
        TestResultImpl pluggableStorage = parent.getPluggableStorage();
        if (pluggableStorage != null) {
            return pluggableStorage.getSkippedTestsByPackage(packageName);
        }

        List<CaseResult> r = new ArrayList<>();
        for (ClassResult clr : classes.values()) {
            for (CaseResult cr : clr.getChildren()) {
                if (cr.isSkipped()) {
                    r.add(cr);
                }
            }
        }
        r.sort(CaseResult.BY_AGE);
        return r;
    }

    //    /**
    //     * If this test failed, then return the build number
    //     * when this test started failing.
    //     */
    //    @Override
    //    TODO: implement! public int getFailedSince() {
    //        return 0;  // (FIXME: generated)
    //    }
    //    /**
    //     * If this test failed, then return the run
    //     * when this test started failing.
    //     */
    //    TODO: implement! @Override
    //    public Run<?, ?> getFailedSinceRun() {
    //        return null;  // (FIXME: generated)
    //    }
    /**
     * @return true if every test was not skipped and every test did not fail, false otherwise.
     */
    @Override
    public boolean isPassed() {
        return failCount == 0 && skipCount == 0;
    }

    public void add(CaseResult r) {
        String n = r.getSimpleName(), sn = safe(n);
        ClassResult c = getClassResult(sn);
        if (c == null) {
            classes.put(sn, c = new ClassResult(this, n));
        }
        c.add(r);
        duration += r.getDuration();
    }

    /**
     * Recount my children
     */
    @Override
    public void tally() {
        passCount = 0;
        failCount = 0;
        skipCount = 0;
        duration = 0;

        for (ClassResult cr : classes.values()) {
            cr.tally();
            passCount += cr.getPassCount();
            failCount += cr.getFailCount();
            skipCount += cr.getSkipCount();
            duration += cr.getDuration();
        }
    }

    void freeze() {
        passCount = failCount = skipCount = 0;
        for (ClassResult cr : classes.values()) {
            cr.freeze();
            passCount += cr.getPassCount();
            failCount += cr.getFailCount();
            skipCount += cr.getSkipCount();
        }
    }

    @Override
    public int compareTo(PackageResult that) {
        if (this.equals(that)) {
            return 0;
        }
        int r = this.packageName.compareTo(that.packageName);
        if (r != 0) {
            return r;
        }
        // Only equals is exact reference
        return System.identityHashCode(this) >= System.identityHashCode(that) ? 1 : -1;
    }

    // Method overridden to provide explicit declaration of the equivalence relation used
    // as Comparable is also implemented
    @Override
    public boolean equals(Object obj) {
        return (this == obj);
    }

    // Method overridden to provide explicit declaration of the equivalence relation used
    // as Comparable is also implemented
    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }

    @Override
    public String getDisplayName() {
        return TestNameTransformer.getTransformedName(packageName);
    }

    public void setStartTime(long time) {
        startTime = time;
    }

    private static final long serialVersionUID = 1L;
}
