package org.junit;

public class ComparisonFailure extends AssertionError {

    private final String expected;
    private final String actual;

    public ComparisonFailure(String message, String expected, String actual) {
        super(formatMessage(message, expected, actual));
        this.expected = expected;
        this.actual = actual;
    }

    public String getExpected() {
        return expected;
    }

    public String getActual() {
        return actual;
    }

    private static String formatMessage(String message, String expected, String actual) {
        String prefix = (message == null || message.isEmpty()) ? "" : message + " ";
        return prefix + "expected:<" + expected + "> but was:<" + actual + ">";
    }
}
