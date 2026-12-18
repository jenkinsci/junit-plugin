package hudson.tasks.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

class AbstractTestResultActionTest {
    @Test
    void scaleFourLeavesTwentyPercentHealthForOneFailureInFive() {
        AbstractTestResultAction<?> action = mock(AbstractTestResultAction.class);
        when(action.getTotalCount()).thenReturn(5);
        when(action.getFailCount()).thenReturn(1);
        when(action.getHealthScaleFactor()).thenReturn(4.0);
        when(action.getBuildHealth()).thenCallRealMethod();

        assertEquals(20, action.getBuildHealth().getScore());
    }
}
