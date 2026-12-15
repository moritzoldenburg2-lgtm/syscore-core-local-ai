package org.junit.runner;

import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunListener;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Result implements Serializable {

    private int runCount;
    private int ignoreCount;
    private final List<Failure> failures = new ArrayList<>();

    public int getRunCount() {
        return runCount;
    }

    public int getFailureCount() {
        return failures.size();
    }

    public int getIgnoreCount() {
        return ignoreCount;
    }

    public List<Failure> getFailures() {
        return Collections.unmodifiableList(failures);
    }

    public boolean wasSuccessful() {
        return failures.isEmpty();
    }

    public RunListener createListener() {
        return new RunListener() {
            @Override
            public void testFinished(Description description) {
                runCount++;
            }

            @Override
            public void testFailure(Failure failure) {
                failures.add(failure);
            }

            @Override
            public void testIgnored(Description description) {
                ignoreCount++;
            }
        };
    }
}
