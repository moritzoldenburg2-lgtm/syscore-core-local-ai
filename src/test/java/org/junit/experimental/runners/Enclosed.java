package org.junit.experimental.runners;

import org.junit.runner.Description;
import org.junit.runner.Request;
import org.junit.runner.Runner;
import org.junit.runner.notification.RunNotifier;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

public class Enclosed extends Runner {

    private final Class<?> suiteClass;
    private final List<Runner> runners = new ArrayList<>();

    public Enclosed(Class<?> klass) {
        this.suiteClass = klass;
        for (Class<?> member : klass.getClasses()) {
            if (!Modifier.isAbstract(member.getModifiers())) {
                runners.add(Request.aClass(member).getRunner());
            }
        }
    }

    @Override
    public Description getDescription() {
        Description suite = Description.createSuiteDescription(suiteClass);
        for (Runner r : runners) {
            suite.addChild(r.getDescription());
        }
        return suite;
    }

    @Override
    public void run(RunNotifier notifier) {
        for (Runner r : runners) {
            r.run(notifier);
        }
    }
}
