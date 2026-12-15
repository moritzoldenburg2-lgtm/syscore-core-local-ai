package org.junit.internal.builders;

import org.junit.Ignore;
import org.junit.runner.Description;
import org.junit.runner.Runner;
import org.junit.runner.notification.RunNotifier;
import org.junit.runners.model.RunnerBuilder;

public class IgnoredBuilder extends RunnerBuilder {

    @Override
    public Runner runnerForClass(Class<?> testClass) {
        if (testClass.getAnnotation(Ignore.class) != null) {
            return new Runner() {
                @Override
                public Description getDescription() {
                    return Description.createSuiteDescription(testClass);
                }

                @Override
                public void run(RunNotifier notifier) {
                    notifier.fireTestIgnored(getDescription());
                }
            };
        }
        return null;
    }
}
