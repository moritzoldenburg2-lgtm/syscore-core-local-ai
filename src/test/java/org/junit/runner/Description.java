package org.junit.runner;

import java.io.Serializable;
import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;

public class Description implements Serializable {

    public static final Description EMPTY = new Description(null, "No Tests", null);

    private final Class<?> testClass;
    private final String displayName;
    private final String methodName;
    private final Annotation[] annotations;
    private final ArrayList<Description> children = new ArrayList<>();

    private Description(Class<?> testClass, String displayName, String methodName, Annotation... annotations) {
        this.testClass = testClass;
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.methodName = methodName;
        this.annotations = annotations == null ? new Annotation[0] : annotations.clone();
    }

    public static Description createSuiteDescription(Class<?> testClass) {
        return new Description(testClass, testClass.getName(), null, testClass.getAnnotations());
    }

    public static Description createSuiteDescription(String name, Annotation... annotations) {
        return new Description(null, name, null, annotations);
    }

    public static Description createTestDescription(Class<?> clazz, String name, Annotation... annotations) {
        return new Description(clazz, name + "(" + clazz.getName() + ")", name, annotations);
    }

    public static Description createTestDescription(Class<?> clazz, String name) {
        return createTestDescription(clazz, name, new Annotation[0]);
    }

    public void addChild(Description description) {
        children.add(Objects.requireNonNull(description, "description"));
    }

    public ArrayList<Description> getChildren() {
        return new ArrayList<>(children);
    }

    public boolean isSuite() {
        return !isTest();
    }

    public boolean isTest() {
        return children.isEmpty() && methodName != null;
    }

    public boolean isEmpty() {
        return equals(EMPTY);
    }

    public int testCount() {
        if (isTest()) {
            return 1;
        }
        int count = 0;
        for (Description child : children) {
            count += child.testCount();
        }
        return count;
    }

    public <T extends Annotation> T getAnnotation(Class<T> annotationType) {
        for (Annotation each : annotations) {
            if (each.annotationType().equals(annotationType)) {
                return annotationType.cast(each);
            }
        }
        return null;
    }

    public Collection<Annotation> getAnnotations() {
        return Collections.unmodifiableList(Arrays.asList(annotations));
    }

    public Class<?> getTestClass() {
        return testClass;
    }

    public String getClassName() {
        return testClass != null ? testClass.getName() : displayName;
    }

    public String getMethodName() {
        return methodName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public int hashCode() {
        return displayName.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Description other)) {
            return false;
        }
        return displayName.equals(other.displayName);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
