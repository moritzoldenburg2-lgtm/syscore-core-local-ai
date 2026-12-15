package org.junit.runner.manipulation;

import org.junit.runner.Description;

public abstract class Filter {

    public static final Filter ALL = new Filter() {
        @Override
        public boolean shouldRun(Description description) {
            return true;
        }

        @Override
        public String describe() {
            return "all tests";
        }

        @Override
        public void apply(Object child) {
            // keep all
        }
    };

    public abstract boolean shouldRun(Description description);

    public abstract String describe();

    public void apply(Object child) throws NoTestsRemainException {
        if (child instanceof Filterable filterable) {
            filterable.filter(this);
        }
    }
}
