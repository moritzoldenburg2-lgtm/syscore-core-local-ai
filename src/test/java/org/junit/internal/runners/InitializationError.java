package org.junit.internal.runners;

public class InitializationError extends Exception {

    public InitializationError(Throwable... errors) {
        super(errors.length == 0 ? null : errors[0]);
    }

    public InitializationError(String string) {
        super(string);
    }
}
