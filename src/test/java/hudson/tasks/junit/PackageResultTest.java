package hudson.tasks.junit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PackageResultTest {

    @TempDir
    private File tmp;

    private TestResult parseXml(String xml) throws Exception {
        File report = File.createTempFile("TEST-report-", ".xml", tmp);
        Files.writeString(report.toPath(), xml, StandardCharsets.UTF_8);
        TestResult result = new TestResult();
        result.parse(report, null);
        result.tally();
        return result;
    }

    @Test
    void findCorrespondingResultWhenPackageNameIsSubstringOfClassName() throws Exception {
        TestResult result = parseXml("<testsuite name='ui.BuildTest' tests='1'>"
                + "<testcase classname='ui.BuildTest' name='testRender' time='0.01'/>"
                + "</testsuite>");

        PackageResult pkg = result.byPackage("ui");
        assertNotNull(pkg);
        ClassResult cls = pkg.getClassResult("BuildTest");
        assertNotNull(cls);
        CaseResult tc = cls.getCaseResult("testRender");
        assertNotNull(tc);

        assertEquals(tc, result.findCorrespondingResult(tc.getId()));
        assertEquals(cls, result.findCorrespondingResult(cls.getId()));
    }

    @Test
    void findCorrespondingResultWhenPackageNameIsSubstringOfCaseName() throws Exception {
        TestResult result = parseXml("<testsuite name='io.FooTest' tests='1'>"
                + "<testcase classname='io.FooTest' name='testValidation' time='0.01'/>"
                + "</testsuite>");

        PackageResult pkg = result.byPackage("io");
        assertNotNull(pkg);
        ClassResult cls = pkg.getClassResult("FooTest");
        assertNotNull(cls);
        CaseResult tc = cls.getCaseResult("testValidation");
        assertNotNull(tc);

        assertEquals(tc, result.findCorrespondingResult(tc.getId()));
    }

    @Test
    void findCorrespondingResultEndToEndWhenClassNameIsSubstringOfCaseName() throws Exception {
        TestResult result = parseXml("<testsuite name='com.example.LoginTest' tests='1'>"
                + "<testcase classname='com.example.LoginTest' name='testLoginTestFailure' time='0.01'/>"
                + "</testsuite>");

        PackageResult pkg = result.byPackage("com.example");
        assertNotNull(pkg);
        ClassResult cls = pkg.getClassResult("LoginTest");
        assertNotNull(cls);
        CaseResult tc = cls.getCaseResult("testLoginTestFailure");
        assertNotNull(tc);

        assertEquals(tc, result.findCorrespondingResult(tc.getId()));
    }

    @Test
    void findCorrespondingResultWithPrefixedPackagePath() throws Exception {
        TestResult result = parseXml("<testsuite name='ui.BuildTest' tests='1'>"
                + "<testcase classname='ui.BuildTest' name='testRender' time='0.01'/>"
                + "</testsuite>");

        PackageResult pkg = result.byPackage("ui");
        assertNotNull(pkg);
        ClassResult cls = pkg.getClassResult("BuildTest");
        assertNotNull(cls);
        CaseResult tc = cls.getCaseResult("testRender");
        assertNotNull(tc);

        assertEquals(tc, pkg.findCorrespondingResult("junit/ui/BuildTest/testRender"));
        assertEquals(tc, pkg.findCorrespondingResult("ui/BuildTest/testRender"));
    }

    @Test
    void findCorrespondingResultDoesNotMatchSlicedClassName() throws Exception {
        TestResult result = parseXml("<testsuite name='ui.dTest' tests='1'>"
                + "<testcase classname='ui.dTest' name='testRender' time='0.01'/>"
                + "</testsuite>");

        PackageResult pkg = result.byPackage("ui");
        assertNotNull(pkg);

        assertNull(pkg.findCorrespondingResult("BuildTest/testRender"));
    }
}
