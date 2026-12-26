package hudson.tasks.junit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TimeToFloatTest {

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "1.5; 1.5",
        "0.123; 0.123",
        "12; 12.0",
        "1,000; 1000.0",
        "1,234,567; 1234567.0",
        "1,5; 1.5",
        "0,123; 0.123",
        "12,75; 12.75",
        "-1.5; -1.5",
    })
    void parsesDurations(String input, float expected) {
        assertEquals(expected, new TimeToFloat(input).parse(), 0.0001f, input);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "abc"})
    void unparseableDurationsAreZero(String input) {
        assertEquals(0.0f, new TimeToFloat(input).parse(), 0.0001f, input);
    }

    @Test
    void nullIsZero() {
        assertEquals(0.0f, new TimeToFloat(null).parse(), 0.0001f);
    }
}
