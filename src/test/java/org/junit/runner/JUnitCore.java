package org.junit.runner;

import org.junit.runner.notification.RunListener;
import org.junit.runner.notification.RunNotifier;

public class JUnitCore {

    private final RunNotifier notifier = new RunNotifier();

    public Result run(Class<?>... classes) {
        Result result = new Result();
        RunListener listener = result.createListener();
        notifier.addFirstListener(listener);
        try {
            for (Class<?> clazz : classes) {
                Runner runner = Request.aClass(clazz).getRunner();
                notifier.fireTestRunStarted(runner.getDescription());
                runner.run(notifier);
            }
            notifier.fireTestRunFinished(result);
        } finally {
            removeListener(listener);
        }
        return result;
    }

    public Result run(Request request) {
        return run(request.getRunner());
    }

    public Result run(Runner runner) {
        Result result = new Result();
        RunListener listener = result.createListener();
        notifier.addFirstListener(listener);
        try {
            notifier.fireTestRunStarted(runner.getDescription());
            runner.run(notifier);
            notifier.fireTestRunFinished(result);
        } finally {
            removeListener(listener);
        }
        return result;
    }

    public void addListener(RunListener listener) {
        notifier.addListener(listener);
    }

    public void removeListener(RunListener listener) {
        notifier.removeListener(listener);
    }
}
