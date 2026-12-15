package org.junit.internal.runners;

import org.junit.runners.BlockJUnit4ClassRunner;

@Deprecated
public class JUnit4ClassRunner extends BlockJUnit4ClassRunner {
    public JUnit4ClassRunner(Class<?> klass) throws org.junit.runners.model.InitializationError {
        super(klass);
    }
}
