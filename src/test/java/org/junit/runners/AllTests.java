package org.junit.runners;

import org.junit.runners.model.InitializationError;

public class AllTests extends BlockJUnit4ClassRunner {
    public AllTests(Class<?> klass) throws InitializationError {
        super(klass);
    }
}
