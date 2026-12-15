package org.junit.internal.builders;

import junit.framework.TestCase;
import org.junit.internal.runners.JUnit38ClassRunner;
import org.junit.runner.RunWith;
import org.junit.runner.Runner;
import org.junit.runners.model.RunnerBuilder;

import java.util.Arrays;
import java.util.List;

public class AllDefaultPossibilitiesBuilder extends RunnerBuilder {

    private final boolean canUseSuiteMethod;

    public AllDefaultPossibilitiesBuilder() {
        this(true);
    }

    @Deprecated
    public AllDefaultPossibilitiesBuilder(boolean canUseSuiteMethod) {
        this.canUseSuiteMethod = canUseSuiteMethod;
    }

    @Override
    public Runner runnerForClass(Class<?> testClass) throws Throwable {
        List<RunnerBuilder> builders = Arrays.asList(
                ignoredBuilder(),
                annotatedBuilder(),
                canUseSuiteMethod ? suiteMethodBuilder() : nullBuilder(),
                junit3Builder(),
                junit4Builder());
        for (RunnerBuilder each : builders) {
            Runner runner = each.runnerForClass(testClass);
            if (runner != null) {
                return runner;
            }
        }
        return null;
    }

    protected JUnit4Builder junit4Builder() {
        return new JUnit4Builder();
    }

    protected RunnerBuilder junit3Builder() {
        return new RunnerBuilder() {
            @Override
            public Runner runnerForClass(Class<?> testClass) throws Throwable {
                if (TestCase.class.isAssignableFrom(testClass)) {
                    return new JUnit38ClassRunner(testClass);
                }
                return null;
            }
        };
    }

    protected RunnerBuilder annotatedBuilder() {
        return new RunnerBuilder() {
            @Override
            public Runner runnerForClass(Class<?> testClass) throws Throwable {
                RunWith annotation = testClass.getAnnotation(RunWith.class);
                if (annotation != null) {
                    Class<? extends Runner> runnerClass = annotation.value();
                    try {
                        return runnerClass.getConstructor(Class.class).newInstance(testClass);
                    } catch (NoSuchMethodException e) {
                        return runnerClass.getConstructor(Class.class, RunnerBuilder.class)
                                .newInstance(testClass, AllDefaultPossibilitiesBuilder.this);
                    }
                }
                return null;
            }
        };
    }

    protected IgnoredBuilder ignoredBuilder() {
        return new IgnoredBuilder();
    }

    protected RunnerBuilder suiteMethodBuilder() {
        return nullBuilder();
    }

    private static RunnerBuilder nullBuilder() {
        return new RunnerBuilder() {
            @Override
            public Runner runnerForClass(Class<?> testClass) {
                return null;
            }
        };
    }
}
