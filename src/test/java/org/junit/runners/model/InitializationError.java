package org.junit.runners.model;

import java.util.List;

public class InitializationError extends Exception {

    public InitializationError(List<Throwable> errors) {
        super(errors.isEmpty() ? "Initialization error" : errors.get(0).getMessage(),
                errors.isEmpty() ? null : errors.get(0));
    }

    public InitializationError(Throwable error) {
        super(error);
    }

    public InitializationError(String string) {
        super(string);
    }
}
