package hudson.tasks.junit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PackageResultTest {

    /**
     * Names chosen to trip up lookups that search an id for the parent's name: case names containing their class
     * name, class names containing their package name, siblings whose names are slices of others, duplicate names
     * that get uniquified, names with characters that are not URL-safe, and the default package.
     */
    private static final String REPORT = """
            <testsuites>
              <testsuite name="com.example.LoginTest" tests="4">
                <testcase classname="com.example.LoginTest" name="testLoginTestFailure"/>
                <testcase classname="com.example.LoginTest" name="ailure"/>
                <testcase classname="com.example.LoginTest" name="LoginTest"/>
                <testcase classname="com.example.LoginTest" name="testLoginTestFailure"/>
              </testsuite>
              <testsuite name="ui.BuildTest" tests="1">
                <testcase classname="ui.BuildTest" name="testRender"/>
              </testsuite>
              <testsuite name="ui.dTest" tests="1">
                <testcase classname="ui.dTest" name="testRender"/>
              </testsuite>
              <testsuite name="ui.ui" tests="1">
                <testcase classname="ui.ui" name="ui"/>
              </testsuite>
              <testsuite name="io.FooTest" tests="2">
                <testcase classname="io.FooTest" name="testValidation"/>
                <testcase classname="io.FooTest" name="test[path/with/slashes]"/>
              </testsuite>
              <testsuite name="RootTest" tests="1">
                <testcase classname="RootTest" name="testRootTest"/>
              </testsuite>
            </testsuites>
            """;

    @TempDir
    private File tmp;

    private TestResult parse() throws Exception {
        File report = File.createTempFile("TEST-report-", ".xml", tmp);
        Files.writeString(report.toPath(), REPORT, StandardCharsets.UTF_8);
        TestResult result = new TestResult();
        result.parse(report, null);
        result.tally();
        return result;
    }

    @Test
    void everyResultIsFoundByItsOwnId() throws Exception {
        TestResult result = parse();
        int cases = 0;
        for (PackageResult pkg : result.getChildren()) {
            assertSame(pkg, result.findCorrespondingResult(pkg.getId()), pkg.getId());
            for (ClassResult cls : pkg.getChildren()) {
                assertSame(cls, result.findCorrespondingResult(cls.getId()), cls.getId());
                for (CaseResult tc : cls.getChildren()) {
                    assertSame(tc, result.findCorrespondingResult(tc.getId()), tc.getId());
                    cases++;
                }
            }
        }
        assertEquals(10, cases);
        assertNotNull(
                result.byPackage("com.example").getClassResult("LoginTest").getCaseResult("testLoginTestFailure_2"));
        assertNotNull(result.byPackage("io").getClassResult("FooTest").getCaseResult("test_path_with_slashes_"));
        assertNotNull(result.byPackage("(root)"));
    }

    @Test
    void findsRootResultWithTrailingSlash() throws Exception {
        TestResult result = parse();
        assertSame(result, result.findCorrespondingResult(result.getId() + "/"));
    }

    @Test
    void findsClassByName() throws Exception {
        PackageResult ui = parse().byPackage("ui");
        assertSame(ui.getClassResult("BuildTest"), ui.findCorrespondingResult("BuildTest"));
        assertSame(ui.getClassResult("BuildTest"), ui.findCorrespondingResult("BuildTest/"));
        assertSame(ui.getClassResult("ui"), ui.findCorrespondingResult("ui"));
    }

    @Test
    void findsCaseByClassAndCaseName() throws Exception {
        PackageResult ui = parse().byPackage("ui");
        CaseResult render = ui.getClassResult("BuildTest").getCaseResult("testRender");
        assertNotNull(render);
        assertSame(render, ui.findCorrespondingResult("BuildTest/testRender"));
    }

    @Test
    void missingClassIsNotFound() throws Exception {
        PackageResult ui = parse().byPackage("ui");
        assertNull(ui.findCorrespondingResult("MissingTest"));
        assertNull(ui.findCorrespondingResult("MissingTest/testRender"));
        // cutting everything up to the package name "ui" out of "QuidTest" leaves "dTest", which exists
        assertNull(ui.findCorrespondingResult("QuidTest/testRender"));
    }

    @Test
    void missingCaseIsNotFound() throws Exception {
        PackageResult example = parse().byPackage("com.example");
        assertNull(example.findCorrespondingResult("LoginTest/testMissing"));
        // cutting everything up to the class name out of "testLoginTestXailure" leaves "ailure", which exists
        assertNull(example.findCorrespondingResult("LoginTest/testLoginTestXailure"));
    }

    @Test
    void doesNotStripPrefixes() throws Exception {
        PackageResult ui = parse().byPackage("ui");
        assertNull(ui.findCorrespondingResult("junit/ui/BuildTest/testRender"));
        assertNull(ui.findCorrespondingResult("ui/BuildTest/testRender"));
    }
}
