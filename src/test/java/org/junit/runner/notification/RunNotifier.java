package org.junit.runner.notification;

import org.junit.runner.Description;
import org.junit.runner.Result;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class RunNotifier {

    private final List<RunListener> listeners = new CopyOnWriteArrayList<>();

    public void addListener(RunListener listener) {
        if (listener == null) {
            throw new NullPointerException("listener cannot be null");
        }
        listeners.add(listener);
    }

    public void addFirstListener(RunListener listener) {
        if (listener == null) {
            throw new NullPointerException("listener cannot be null");
        }
        listeners.add(0, listener);
    }

    public void removeListener(RunListener listener) {
        if (listener == null) {
            throw new NullPointerException("listener cannot be null");
        }
        listeners.remove(listener);
    }

    public void fireTestRunStarted(Description description) {
        for (RunListener listener : listeners) {
            try {
                listener.testRunStarted(description);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void fireTestRunFinished(Result result) {
        for (RunListener listener : listeners) {
            try {
                listener.testRunFinished(result);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void fireTestStarted(Description description) {
        for (RunListener listener : listeners) {
            try {
                listener.testStarted(description);
            } catch (Exception e) {
                fireTestFailure(new Failure(description, e));
            }
        }
    }

    public void fireTestFailure(Failure failure) {
        for (RunListener listener : listeners) {
            try {
                listener.testFailure(failure);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void fireTestAssumptionFailed(Failure failure) {
        for (RunListener listener : listeners) {
            listener.testAssumptionFailure(failure);
        }
    }

    public void fireTestIgnored(Description description) {
        for (RunListener listener : listeners) {
            try {
                listener.testIgnored(description);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    public void fireTestFinished(Description description) {
        for (RunListener listener : listeners) {
            try {
                listener.testFinished(description);
            } catch (Exception e) {
                fireTestFailure(new Failure(description, e));
            }
        }
    }
}
