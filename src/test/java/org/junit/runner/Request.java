package org.junit.runner;

import org.junit.internal.builders.AllDefaultPossibilitiesBuilder;
import org.junit.runner.manipulation.Filter;
import org.junit.runner.manipulation.NoTestsRemainException;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunNotifier;

public abstract class Request {

    public static Request aClass(Class<?> clazz) {
        Runner runner = new AllDefaultPossibilitiesBuilder().safeRunnerForClass(clazz);
        return runner(runner);
    }

    public static Request runner(Runner runner) {
        return new Request() {
            @Override
            public Runner getRunner() {
                return runner;
            }
        };
    }

    public Request filterWith(Filter filter) {
        Runner runner = getRunner();
        try {
            filter.apply(runner);
            return runner(runner);
        } catch (NoTestsRemainException e) {
            return runner(new Runner() {
                @Override
                public Description getDescription() {
                    return Description.createSuiteDescription("Filter");
                }

                @Override
                public void run(RunNotifier notifier) {
                    notifier.fireTestFailure(new Failure(getDescription(), e));
                }
            });
        }
    }

    public abstract Runner getRunner();
}
