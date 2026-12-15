package org.junit.runner.notification;

import org.junit.runner.Description;

import java.io.Serializable;

public class Failure implements Serializable {

    private final Description description;
    private final Throwable thrownException;

    public Failure(Description description, Throwable thrownException) {
        this.description = description;
        this.thrownException = thrownException;
    }

    public String getTestHeader() {
        return description.getDisplayName();
    }

    public Description getDescription() {
        return description;
    }

    public Throwable getException() {
        return thrownException;
    }

    public String getMessage() {
        return thrownException == null ? null : thrownException.getMessage();
    }

    @Override
    public String toString() {
        return getTestHeader() + ": " + (thrownException == null ? "" : thrownException.getMessage());
    }
}
