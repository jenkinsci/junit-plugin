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

        TestResult result = classResult.findCorrespondingResult("testCase");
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
        ClassResult classResult = new ClassResult(null, "com.example.LoginTest");
        CaseResult caseResult = new CaseResult(null, "testLoginTestFailure", null);
        classResult.add(caseResult);

        assertEquals(caseResult, classResult.findCorrespondingResult("testLoginTestFailure"));
    }

    @Test
    void testFindCorrespondingResultWhereCaseResultNameIsClassResultName() {
        ClassResult classResult = new ClassResult(null, "com.example.LoginTest");
        CaseResult caseResult = new CaseResult(null, "LoginTest", null);
        classResult.add(caseResult);

        assertEquals(caseResult, classResult.findCorrespondingResult("LoginTest"));
    }

    @Test
    void testFindCorrespondingResultDoesNotReturnSiblingNamedAfterTheRestOfTheName() {
        ClassResult classResult = new ClassResult(null, "com.example.LoginTest");
        CaseResult failure = new CaseResult(null, "testLoginTestFailure", null);
        CaseResult ailure = new CaseResult(null, "ailure", null);
        classResult.add(failure);
        classResult.add(ailure);

        assertEquals(failure, classResult.findCorrespondingResult("testLoginTestFailure"));
        assertEquals(ailure, classResult.findCorrespondingResult("ailure"));
    }

    @Test
    void testFindCorrespondingResultOfMissingCaseDoesNotReturnSibling() {
        ClassResult classResult = new ClassResult(null, "com.example.LoginTest");
        classResult.add(new CaseResult(null, "ailure", null));

        assertNull(classResult.findCorrespondingResult("testLoginTestFailure"));
        assertNull(classResult.findCorrespondingResult("testMissing"));
    }

    @Test
    void testFindCorrespondingResultDoesNotStripPrefixes() {
        ClassResult classResult = new ClassResult(null, "com.example.ExampleTest");
        classResult.add(new CaseResult(null, "testCase", null));

        assertNull(classResult.findCorrespondingResult("ExampleTest/testCase"));
        assertNull(classResult.findCorrespondingResult("extraprefix.com.example.ExampleTest.testCase"));
    }
}
