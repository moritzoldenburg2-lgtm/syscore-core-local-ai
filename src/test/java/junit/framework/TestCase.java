package junit.framework;

import org.junit.Assert;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public abstract class TestCase extends Assert {

    private String name;

    protected TestCase() {
    }

    protected TestCase(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    protected void setUp() throws Exception {
    }

    protected void tearDown() throws Exception {
    }

    public void runBare(Method method) throws Throwable {
        Throwable exception = null;
        setUp();
        try {
            method.setAccessible(true);
            method.invoke(this);
        } catch (InvocationTargetException e) {
            exception = e.getTargetException();
        } catch (Throwable running) {
            exception = running;
        } finally {
            try {
                tearDown();
            } catch (Throwable tearingDown) {
                if (exception == null) {
                    exception = tearingDown;
                }
            }
        }
        if (exception != null) {
            throw exception;
        }
    }
}
