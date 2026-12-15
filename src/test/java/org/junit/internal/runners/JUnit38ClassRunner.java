package org.junit.internal.runners;

import junit.framework.TestCase;
import org.junit.runner.Description;
import org.junit.runner.Runner;
import org.junit.runner.manipulation.Filter;
import org.junit.runner.manipulation.Filterable;
import org.junit.runner.manipulation.NoTestsRemainException;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunNotifier;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class JUnit38ClassRunner extends Runner implements Filterable {

    private final Class<?> testClass;
    private final List<Method> testMethods = new ArrayList<>();

    public JUnit38ClassRunner(Class<?> klass) {
        this.testClass = klass;
        for (Method m : klass.getMethods()) {
            if (m.getName().startsWith("test")
                    && m.getParameterCount() == 0
                    && m.getReturnType() == Void.TYPE
                    && Modifier.isPublic(m.getModifiers())) {
                testMethods.add(m);
            }
        }
        testMethods.sort(Comparator.comparing(Method::getName));
    }

    @Override
    public Description getDescription() {
        Description suite = Description.createSuiteDescription(testClass);
        for (Method m : testMethods) {
            suite.addChild(Description.createTestDescription(testClass, m.getName()));
        }
        return suite;
    }

    @Override
    public void filter(Filter filter) throws NoTestsRemainException {
        for (Iterator<Method> it = testMethods.iterator(); it.hasNext(); ) {
            Method m = it.next();
            if (!filter.shouldRun(Description.createTestDescription(testClass, m.getName()))) {
                it.remove();
            }
        }
        if (testMethods.isEmpty()) {
            throw new NoTestsRemainException();
        }
    }

    @Override
    public void run(RunNotifier notifier) {
        for (Method m : testMethods) {
            Description desc = Description.createTestDescription(testClass, m.getName());
            notifier.fireTestStarted(desc);
            try {
                Constructor<?> ctor = testClass.getDeclaredConstructor();
                ctor.setAccessible(true);
                TestCase instance = (TestCase) ctor.newInstance();
                instance.setName(m.getName());
                instance.runBare(m);
            } catch (InvocationTargetException e) {
                notifier.fireTestFailure(new Failure(desc, e.getTargetException()));
            } catch (Throwable t) {
                notifier.fireTestFailure(new Failure(desc, t));
            } finally {
                notifier.fireTestFinished(desc);
            }
        }
    }
}
