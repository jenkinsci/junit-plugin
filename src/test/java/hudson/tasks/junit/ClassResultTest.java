package hudson.tasks.junit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import hudson.tasks.test.TestResult;
import org.junit.jupiter.api.Test;

class ClassResultTest {

    @Test
    void testFindCorrespondingResult() {
        ClassResult classResult = new ClassResult(null, "com.example.ExampleTest");

        CaseResult caseResult = new CaseResult(null, "testCase", null);

        classResult.add(caseResult);

        TestResult result = classResult.findCorrespondingResult("extraprefix.com.example.ExampleTest.testCase");
        assertEquals(caseResult, result);
    }

    @Test
    void testFindCorrespondingResultWhereClassResultNameIsNotSubstring() {
        ClassResult classResult = new ClassResult(null, "aaaa");

        CaseResult caseResult = new CaseResult(null, "tc_bbbb", null);

        classResult.add(caseResult);

        TestResult result = classResult.findCorrespondingResult("tc_bbbb");
        assertEquals(caseResult, result);
    }

    @Test
    void testFindCorrespondingResultWhereClassResultNameIsLastInCaseResultName() {
        ClassResult classResult = new ClassResult(null, "aaaa");

        CaseResult caseResult = new CaseResult(null, "tc_aaaa", null);

        classResult.add(caseResult);

        TestResult result = classResult.findCorrespondingResult("tc_aaaa");
        assertEquals(caseResult, result);
    }

    @Test
    void testFindCorrespondingResultWhereClassResultNameIsInMiddleOfCaseResultName() {
        ClassResult loginClassResult = new ClassResult(null, "com.example.LoginTest");
        CaseResult loginCaseResult = new CaseResult(null, "testLoginTestFailure", null);
        loginClassResult.add(loginCaseResult);

        assertEquals(loginCaseResult, loginClassResult.findCorrespondingResult("testLoginTestFailure"));

        ClassResult aaaaClassResult = new ClassResult(null, "aaaa");
        CaseResult aaaaCaseResult = new CaseResult(null, "tc_aaaa_1", null);
        aaaaClassResult.add(aaaaCaseResult);

        assertEquals(aaaaCaseResult, aaaaClassResult.findCorrespondingResult("tc_aaaa_1"));
    }

    @Test
    void testFindCorrespondingResultWithSlashPrefix() {
        ClassResult classResult = new ClassResult(null, "com.example.ExampleTest");
        CaseResult caseResult = new CaseResult(null, "testCase", null);
        classResult.add(caseResult);

        assertEquals(caseResult, classResult.findCorrespondingResult("junit/com.example/ExampleTest/testCase"));
        assertEquals(caseResult, classResult.findCorrespondingResult("ExampleTest/testCase"));
    }

    @Test
    void testFindCorrespondingResultDoesNotMatchSlicedSubstring() {
        ClassResult classResult = new ClassResult(null, "com.example.LoginTest");
        CaseResult unrelated = new CaseResult(null, "ailure", null);
        classResult.add(unrelated);

        assertNull(classResult.findCorrespondingResult("testLoginTestFailure"));
    }
}
