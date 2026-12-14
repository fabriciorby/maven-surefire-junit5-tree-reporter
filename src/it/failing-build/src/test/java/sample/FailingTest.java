package sample;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Failing Sample")
class FailingTest {

    @Test
    @DisplayName("Should pass")
    void passes() {
        assertEquals(1, 1);
    }

    @Test
    @DisplayName("Should fail")
    void fails() {
        assertEquals(1, 2);
    }

    @Nested
    @DisplayName("Inner")
    class InnerTest {

        @Test
        @DisplayName("Inner test should pass")
        void passes() {
            assertEquals(1, 1);
        }
    }
}
