package org.junit.runners.model;

import org.junit.runner.Runner;

public abstract class RunnerBuilder {

    public abstract Runner runnerForClass(Class<?> testClass) throws Throwable;

    public Runner safeRunnerForClass(Class<?> testClass) {
        try {
            return runnerForClass(testClass);
        } catch (Throwable e) {
            throw new RuntimeException("Failed to create runner for " + testClass.getName(), e);
        }
    }
}
