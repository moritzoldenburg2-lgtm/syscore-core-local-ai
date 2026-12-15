package org.junit.runners;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.Description;
import org.junit.runner.Runner;
import org.junit.runner.manipulation.Filter;
import org.junit.runner.manipulation.Filterable;
import org.junit.runner.manipulation.NoTestsRemainException;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunNotifier;
import org.junit.runners.model.InitializationError;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public class BlockJUnit4ClassRunner extends Runner implements Filterable {

    private final Class<?> testClass;
    private final List<Method> testMethods;
    private final List<Method> beforeClassMethods;
    private final List<Method> afterClassMethods;
    private final List<Method> beforeMethods;
    private final List<Method> afterMethods;

    public BlockJUnit4ClassRunner(Class<?> testClass) throws InitializationError {
        if (testClass == null) {
            throw new InitializationError("Test class cannot be null");
        }
        this.testClass = testClass;
        this.testMethods = collectAnnotatedMethods(testClass, Test.class, false);
        this.beforeClassMethods = collectAnnotatedMethods(testClass, BeforeClass.class, true);
        this.afterClassMethods = collectAnnotatedMethods(testClass, AfterClass.class, true);
        this.beforeMethods = collectAnnotatedMethods(testClass, Before.class, false);
        this.afterMethods = collectAnnotatedMethods(testClass, After.class, false);
        if (this.testMethods.isEmpty()) {
            throw new InitializationError("No runnable @Test methods in " + testClass.getName());
        }
    }

    @Override
    public Description getDescription() {
        Description suite = Description.createSuiteDescription(testClass);
        for (Method method : testMethods) {
            suite.addChild(describeChild(method));
        }
        return suite;
    }

    protected Description describeChild(Method method) {
        return Description.createTestDescription(testClass, method.getName(), method.getAnnotations());
    }

    @Override
    public void filter(Filter filter) throws NoTestsRemainException {
        for (Iterator<Method> it = testMethods.iterator(); it.hasNext(); ) {
            Method method = it.next();
            if (!filter.shouldRun(describeChild(method))) {
                it.remove();
            }
        }
        if (testMethods.isEmpty()) {
            throw new NoTestsRemainException();
        }
    }

    @Override
    public void run(RunNotifier notifier) {
        Description suiteDesc = getDescription();
        try {
            for (Method beforeClass : beforeClassMethods) {
                invokeReflectively(beforeClass, null);
            }
            for (Method method : testMethods) {
                runChild(method, notifier);
            }
        } catch (Throwable t) {
            notifier.fireTestFailure(new Failure(suiteDesc, t));
        } finally {
            for (Method afterClass : afterClassMethods) {
                try {
                    invokeReflectively(afterClass, null);
                } catch (Throwable t) {
                    notifier.fireTestFailure(new Failure(suiteDesc, t));
                }
            }
        }
    }

    private void runChild(Method method, RunNotifier notifier) {
        Description description = describeChild(method);
        if (method.isAnnotationPresent(Ignore.class)) {
            notifier.fireTestIgnored(description);
            return;
        }
        notifier.fireTestStarted(description);
        Throwable primaryFailure = null;
        try {
            Object target = createTestInstance();
            try {
                for (Method before : beforeMethods) {
                    invokeReflectively(before, target);
                }
                executeTestMethod(method, target);
            } catch (Throwable t) {
                primaryFailure = t;
            } finally {
                for (Method after : afterMethods) {
                    try {
                        invokeReflectively(after, target);
                    } catch (Throwable t) {
                        if (primaryFailure == null) {
                            primaryFailure = t;
                        } else {
                            primaryFailure.addSuppressed(t);
                        }
                    }
                }
            }
        } catch (Throwable t) {
            primaryFailure = t;
        }
        if (primaryFailure != null) {
            notifier.fireTestFailure(new Failure(description, primaryFailure));
        }
        notifier.fireTestFinished(description);
    }

    private Object createTestInstance() throws Throwable {
        Constructor<?> ctor = testClass.getDeclaredConstructor();
        ctor.setAccessible(true);
        try {
            return ctor.newInstance();
        } catch (InvocationTargetException e) {
            throw e.getTargetException();
        }
    }

    private void executeTestMethod(Method method, Object target) throws Throwable {
        Test annotation = method.getAnnotation(Test.class);
        Class<? extends Throwable> expected = annotation == null ? Test.None.class : annotation.expected();
        boolean expectsException = expected != null && expected != Test.None.class;
        Throwable thrown = null;
        try {
            invokeReflectively(method, target);
        } catch (Throwable t) {
            thrown = t;
        }
        if (expectsException) {
            if (thrown == null) {
                throw new AssertionError("Expected exception: " + expected.getName());
            }
            if (!expected.isInstance(thrown)) {
                throw new AssertionError(
                        "Unexpected exception, expected<" + expected.getName()
                                + "> but was<" + thrown.getClass().getName() + ">",
                        thrown);
            }
        } else if (thrown != null) {
            throw thrown;
        }
    }

    private static void invokeReflectively(Method method, Object target) throws Throwable {
        method.setAccessible(true);
        try {
            method.invoke(target);
        } catch (InvocationTargetException e) {
            throw e.getTargetException();
        }
    }

    private static List<Method> collectAnnotatedMethods(
            Class<?> clazz,
            Class<? extends Annotation> annotation,
            boolean requireStatic) {
        List<Method> result = new ArrayList<>();
        List<Class<?>> hierarchy = new ArrayList<>();
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            hierarchy.add(current);
        }
        for (int i = hierarchy.size() - 1; i >= 0; i--) {
            Method[] declared = hierarchy.get(i).getDeclaredMethods();
            List<Method> level = new ArrayList<>();
            for (Method m : declared) {
                if (m.isAnnotationPresent(annotation) && m.getParameterCount() == 0) {
                    if (!requireStatic || Modifier.isStatic(m.getModifiers())) {
                        level.add(m);
                    }
                }
            }
            level.sort(Comparator.comparing(Method::getName));
            result.addAll(level);
        }
        return result;
    }
}
