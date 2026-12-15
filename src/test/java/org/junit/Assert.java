package org.junit;

import org.junit.function.ThrowingRunnable;

import java.util.Objects;

public class Assert {

    protected Assert() {
    }

    public static void assertTrue(boolean condition) {
        assertTrue(null, condition);
    }

    public static void assertTrue(String message, boolean condition) {
        if (!condition) {
            fail(message);
        }
    }

    public static void assertFalse(boolean condition) {
        assertFalse(null, condition);
    }

    public static void assertFalse(String message, boolean condition) {
        assertTrue(message, !condition);
    }

    public static void fail() {
        fail(null);
    }

    public static void fail(String message) {
        if (message == null) {
            throw new AssertionError();
        }
        throw new AssertionError(message);
    }

    public static void assertEquals(Object expected, Object actual) {
        assertEquals(null, expected, actual);
    }

    public static void assertEquals(String message, Object expected, Object actual) {
        if (Objects.equals(expected, actual)) {
            return;
        }
        if (expected instanceof String expectedStr && actual instanceof String actualStr) {
            throw new ComparisonFailure(message == null ? "" : message, expectedStr, actualStr);
        }
        String prefix = (message == null || message.isEmpty()) ? "" : message + " ";
        fail(prefix + "expected:<" + expected + "> but was:<" + actual + ">");
    }

    public static void assertEquals(long expected, long actual) {
        assertEquals(null, expected, actual);
    }

    public static void assertEquals(String message, long expected, long actual) {
        if (expected != actual) {
            assertEquals(message, Long.valueOf(expected), Long.valueOf(actual));
        }
    }

    public static void assertEquals(double expected, double actual, double delta) {
        assertEquals(null, expected, actual, delta);
    }

    public static void assertEquals(String message, double expected, double actual, double delta) {
        if (Double.compare(expected, actual) == 0) {
            return;
        }
        if (!(Math.abs(expected - actual) <= delta)) {
            assertEquals(message, Double.valueOf(expected), Double.valueOf(actual));
        }
    }

    public static void assertNotEquals(Object unexpected, Object actual) {
        assertNotEquals(null, unexpected, actual);
    }

    public static void assertNotEquals(String message, Object unexpected, Object actual) {
        if (Objects.equals(unexpected, actual)) {
            String prefix = (message == null || message.isEmpty()) ? "" : message + ". ";
            fail(prefix + "Values should be different. Actual: " + actual);
        }
    }

    public static void assertNull(Object object) {
        assertNull(null, object);
    }

    public static void assertNull(String message, Object object) {
        if (object != null) {
            String prefix = (message == null || message.isEmpty()) ? "" : message + " ";
            fail(prefix + "expected null, but was:<" + object + ">");
        }
    }

    public static void assertNotNull(Object object) {
        assertNotNull(null, object);
    }

    public static void assertNotNull(String message, Object object) {
        assertTrue(message, object != null);
    }

    public static void assertSame(Object expected, Object actual) {
        assertSame(null, expected, actual);
    }

    public static void assertSame(String message, Object expected, Object actual) {
        if (expected != actual) {
            String prefix = (message == null || message.isEmpty()) ? "" : message + " ";
            fail(prefix + "expected same:<" + expected + "> was not:<" + actual + ">");
        }
    }

    public static void assertNotSame(Object unexpected, Object actual) {
        assertNotSame(null, unexpected, actual);
    }

    public static void assertNotSame(String message, Object unexpected, Object actual) {
        if (unexpected == actual) {
            String prefix = (message == null || message.isEmpty()) ? "" : message + " ";
            fail(prefix + "expected not same");
        }
    }

    public static <T extends Throwable> T assertThrows(Class<T> expectedThrowable, ThrowingRunnable runnable) {
        return assertThrows(null, expectedThrowable, runnable);
    }

    public static <T extends Throwable> T assertThrows(
            String message,
            Class<T> expectedThrowable,
            ThrowingRunnable runnable) {
        try {
            runnable.run();
        } catch (Throwable actualThrown) {
            if (expectedThrowable.isInstance(actualThrown)) {
                return expectedThrowable.cast(actualThrown);
            }
            String prefix = (message == null || message.isEmpty()) ? "" : message + ": ";
            AssertionError mismatch = new AssertionError(
                    prefix + "unexpected exception type thrown; expected:<"
                            + expectedThrowable.getName() + "> but was:<"
                            + actualThrown.getClass().getName() + ">",
                    actualThrown);
            throw mismatch;
        }
        String prefix = (message == null || message.isEmpty()) ? "" : message + ": ";
        throw new AssertionError(
                prefix + "expected " + expectedThrowable.getName() + " to be thrown, but nothing was thrown");
    }
}
