package org.junit.runner.manipulation;

public class NoTestsRemainException extends Exception {
    public NoTestsRemainException() {
        super("No tests remain after filtering");
    }
}
